package com.jacqulin.taskmanager.core.data.repository

import android.util.Log
import com.jacqulin.core.tendo.speech.OfflineDictation
import com.jacqulin.taskmanager.core.data.repository.speechmodel.SpeechModelRepository
import com.jacqulin.taskmanager.core.model.VoiceInputMode
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechRecognitionEvent
import com.jacqulin.taskmanager.core.model.voice.SpeechRecognitionException
import com.jacqulin.taskmanager.core.model.voice.SpeechRecognitionFailure
import com.jacqulin.taskmanager.core.storage.speechmodel.SpeechModelStorage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Selects a voice strategy once per session, so settings changes apply to the next session.
 */
@Singleton
internal class VoiceInputRepositoryImpl @Inject constructor(
    private val models: SpeechModelRepository,
    private val storage: SpeechModelStorage,
    private val userDataRepository: UserDataRepository,
    private val liveSpeechRecognitionRepository: LiveSpeechRecognitionRepository,
    private val audioRecorderRepository: AudioRecorderRepository,
    private val speechRecognitionRepository: SpeechRecognitionRepository,
) : VoiceInputRepository {
    private sealed interface Session {
        class Yandex : Session

        sealed class Streaming : Session {
            val result = CompletableDeferred<Result<String>>()
            val stopping = AtomicBoolean(false)
        }

        class Live : Streaming()
        class Offline(val language: SpeechLanguage) : Streaming() {
            val dictation = OfflineDictation()
        }
    }

    private val sessionMutex = Mutex()
    private var activeSession: Session? = null

    override suspend fun start(): Result<Unit> = try {
        sessionMutex.withLock {
            check(activeSession == null) { "Voice input already running" }
            val settings = userDataRepository.userData.first()
            activeSession = when (settings.voiceInputMode) {
                VoiceInputMode.TINY_ASR -> Session.Offline(settings.speechLanguage)
                VoiceInputMode.LIVE -> Session.Live()
                VoiceInputMode.YANDEX_SPEECH -> {
                    audioRecorderRepository.start()
                    Session.Yandex()
                }
            }
        }
        Result.success(Unit)
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        Result.failure(exception)
    }

    override fun listen(): Flow<SpeechRecognitionEvent> = flow {
        val session = sessionMutex.withLock { activeSession } as? Session.Streaming ?: return@flow
        try {
            when (session) {
                is Session.Offline -> emitAll(offlineEvents(session))
                is Session.Live -> liveSpeechRecognitionRepository.listen().collect { event ->
                    when (event) {
                        is SpeechRecognitionEvent.Result -> session.result.complete(Result.success(event.text))
                        is SpeechRecognitionEvent.Error -> {
                            session.result.complete(Result.failure(SpeechRecognitionException(event.reason)))
                        }
                        else -> Unit
                    }
                    // Manual stop delivers its own result. Only automatic completion uses the flow.
                    if (!session.stopping.get() && !session.result.isCancelled) emit(event)
                }
            }
        } finally {
            session.result.cancel()
            clearSession(session)
        }
    }

    private fun offlineEvents(session: Session.Offline): Flow<SpeechRecognitionEvent> =
        channelFlow<SpeechRecognitionEvent> {
            val text = session.dictation.recognize(
                language = session.language.code,
                loadFiles = { verifiedFiles(session.language) },
                onPartial = { send(SpeechRecognitionEvent.PartialResult(it)) },
            )
            if (text.isBlank()) {
                throw SpeechRecognitionException(SpeechRecognitionFailure.NoMatch)
            }
            session.result.complete(Result.success(text))
        }.catch { error ->
            if (error is CancellationException || error !is Exception && error !is LinkageError) throw error
            val failure = when (error) {
                is SpeechRecognitionException -> error
                is SecurityException -> SpeechRecognitionException(SpeechRecognitionFailure.PermissionDenied)
                else -> SpeechRecognitionException(SpeechRecognitionFailure.ServiceUnavailable)
            }
            if (failure.reason != SpeechRecognitionFailure.NoMatch) {
                Log.e(TAG, "Offline dictation failed", error)
            }
            session.result.complete(Result.failure(failure))
            if (!session.stopping.get()) emit(SpeechRecognitionEvent.Error(failure.reason))
        }

    private suspend fun verifiedFiles(language: SpeechLanguage): OfflineDictation.ModelFiles {
        val model = models.getModelByLanguage(language)
        if (model == null || !models.isInstalled(model.id)) {
            throw SpeechRecognitionException(SpeechRecognitionFailure.OfflineModelUnavailable)
        }
        return OfflineDictation.ModelFiles(
            recognizer = storage.getModelFile(model.recognizer.id),
            vad = storage.getModelFile(model.vad.id),
        )
    }

    override suspend fun stop(): Result<String> {
        val session = sessionMutex.withLock { activeSession }
            ?: return Result.failure(IllegalStateException("No active voice session"))
        if (session is Session.Streaming && !session.stopping.compareAndSet(false, true)) {
            return Result.failure(IllegalStateException("Voice input already stopping"))
        }
        return try {
            when (session) {
                is Session.Streaming -> {
                    val timeout = when (session) {
                        is Session.Offline -> {
                            session.dictation.stop()
                            30.seconds
                        }
                        is Session.Live -> {
                            liveSpeechRecognitionRepository.stop()
                            5.seconds
                        }
                    }
                    withTimeoutOrNull(timeout) { session.result.await() }
                        ?: Result.failure(IllegalStateException("Speech recognition timed out"))
                }
                is Session.Yandex -> {
                    val audio = audioRecorderRepository.stop()
                    val tokens = userDataRepository.getYandexTokens()
                    check(tokens.isConfigured) { "Yandex IAM token / folder ID не заданы" }
                    speechRecognitionRepository.recognizeYandex(audio, tokens.iamToken, tokens.folderId)
                        .mapCatching { text ->
                            text.takeIf(String::isNotBlank)
                                ?: throw SpeechRecognitionException(SpeechRecognitionFailure.NoMatch)
                        }
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        } finally {
            clearSession(session)
        }
    }

    override suspend fun cancel() {
        val session = sessionMutex.withLock {
            activeSession.also { activeSession = null }
        }
        if (session is Session.Streaming) {
            session.stopping.set(true)
            session.result.cancel()
        }
        when (session) {
            is Session.Offline -> session.dictation.stop()
            is Session.Live -> liveSpeechRecognitionRepository.stop()
            is Session.Yandex -> audioRecorderRepository.cancel()
            null -> Unit
        }
    }

    private suspend fun clearSession(session: Session) = withContext(NonCancellable) {
        sessionMutex.withLock {
            if (activeSession === session) activeSession = null
        }
    }

    private companion object {
        const val TAG = "VoiceInputSession"
    }
}
