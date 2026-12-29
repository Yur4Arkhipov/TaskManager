package com.jacqulin.core.tendo.speech

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** One instance per utterance. Only the decoder coroutine touches the native session. */
class OfflineDictation {
    data class ModelFiles(val recognizer: File, val vad: File)

    private val stopRequested = AtomicBoolean(false)

    fun stop() {
        stopRequested.set(true)
    }

    suspend fun recognize(
        language: String,
        loadFiles: suspend () -> ModelFiles,
        onPartial: suspend (String) -> Unit,
    ): String = withContext(Dispatchers.Default) {
        var handle = 0L
        val transcript = Transcript()
        var last = ""
        try {
            // Start the microphone before loading weights. Buffer at most ten seconds of PCM.
            samples().collect { block ->
                currentCoroutineContext().ensureActive()
                if (handle == 0L) {
                    val files = loadFiles()
                    currentCoroutineContext().ensureActive()
                    handle = SpeechNativeBridge.openSession(
                        files.recognizer.absolutePath,
                        files.vad.absolutePath,
                        language,
                    )
                    check(handle != 0L)
                }
                val events = SpeechNativeBridge.pushSamples(handle, block)
                val text = transcript.accept(events)
                if (text != last && !stopRequested.get()) {
                    last = text
                    onPartial(text)
                }
            }
            currentCoroutineContext().ensureActive()
            if (handle == 0L) "" else transcript.accept(SpeechNativeBridge.finishSession(handle)).trim()
        } finally {
            if (handle != 0L) SpeechNativeBridge.closeSession(handle)
        }
    }

    @SuppressLint("MissingPermission") // Both entry screens request RECORD_AUDIO before starting.
    private fun samples() = flow {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val format = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioRecord.getMinBufferSize(RATE, channel, format)
        check(minimum > 0) { "16 kHz microphone unavailable" }
        if (stopRequested.get()) return@flow
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            RATE, channel, format, maxOf(minimum, RATE * 2),
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED)
            recorder.startRecording()
            check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            while (!stopRequested.get()) {
                currentCoroutineContext().ensureActive()
                val block = ShortArray(RATE / 10)
                val count = recorder.read(block, 0, block.size, AudioRecord.READ_BLOCKING)
                check(count > 0) { "AudioRecord read failed: $count" }
                emit(if (count == block.size) block else block.copyOf(count))
            }
        } finally {
            recorder.release()
        }
    }.buffer(100).flowOn(Dispatchers.IO)

    companion object {
        val isSupported: Boolean get() = Process.is64Bit()
        private const val RATE = 16_000
    }
}
