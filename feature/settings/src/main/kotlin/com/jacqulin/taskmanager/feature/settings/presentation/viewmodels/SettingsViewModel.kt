package com.jacqulin.taskmanager.feature.settings.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jacqulin.taskmanager.core.domain.settings.AreYandexTokensConfiguredUseCase
import com.jacqulin.taskmanager.core.domain.settings.CheckAndroidSpeechRecognizerAvailabilityUseCase
import com.jacqulin.taskmanager.core.domain.settings.CheckYandexSpeechRecognizerAvailabilityUseCase
import com.jacqulin.taskmanager.core.domain.settings.GetLanguageUseCase
import com.jacqulin.taskmanager.core.domain.settings.ObserveUserDataUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetColorPaletteUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetDarkThemeConfigUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetLanguageUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetSpeechLanguageUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetVoiceInputModeUseCase
import com.jacqulin.taskmanager.core.domain.settings.SetYandexTokensUseCase
import com.jacqulin.taskmanager.core.domain.voice.SpeechModelUseCase
import com.jacqulin.taskmanager.core.model.AppLanguage
import com.jacqulin.taskmanager.core.model.ColorPalette
import com.jacqulin.taskmanager.core.model.DarkThemeConfig
import com.jacqulin.taskmanager.core.model.VoiceInputMode
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.designsystem.R
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsEffect
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsEvent
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsUiState
import com.jacqulin.taskmanager.feature.settings.presentation.model.SpeechModelUiState
import com.jacqulin.taskmanager.feature.settings.presentation.model.UserEditableSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeUserDataUseCase: ObserveUserDataUseCase,
    private val setColorPaletteUseCase: SetColorPaletteUseCase,
    private val setDarkThemeConfigUseCase: SetDarkThemeConfigUseCase,
    private val setVoiceInputModeUseCase: SetVoiceInputModeUseCase,
    private val setYandexTokensUseCase: SetYandexTokensUseCase,
    private val areYandexTokensConfiguredUseCase: AreYandexTokensConfiguredUseCase,
    checkAndroidSpeechRecognizerAvailabilityUseCase: CheckAndroidSpeechRecognizerAvailabilityUseCase,
    checkYandexSpeechRecognizerAvailabilityUseCase: CheckYandexSpeechRecognizerAvailabilityUseCase,
    getLanguageUseCase: GetLanguageUseCase,
    private val setLanguageUseCase: SetLanguageUseCase,
    private val setSpeechLanguageUseCase: SetSpeechLanguageUseCase,
    private val speechModelUseCase: SpeechModelUseCase,
) : ViewModel() {

    private val _effects = MutableSharedFlow<SettingsEffect>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

    private val yandexTokensConfigured = MutableStateFlow<Boolean?>(null)

    private val selectedLanguage = MutableStateFlow(getLanguageUseCase())

    private val yandexSpeechRecognizerAvailable =
        checkYandexSpeechRecognizerAvailabilityUseCase()

    private val androidSpeechRecognizerAvailable =
        checkAndroidSpeechRecognizerAvailabilityUseCase()

    private val speechModel =
        speechModelUseCase.getModelByLanguage(
            SpeechLanguage.RUSSIAN
        )

    private val speechModelUiState: Flow<SpeechModelUiState?> =
        speechModel?.let { model ->
            speechModelUseCase.observe(model.id)
                .map { state ->
                    SpeechModelUiState(
                        model = model,
                        state = state,
                    )
                }
        } ?: flowOf(null)

    init {
        viewModelScope.launch {
            yandexTokensConfigured.value = runCatching {
                areYandexTokensConfiguredUseCase()
            }.getOrDefault(false)
        }
    }

    val settingsUiState: StateFlow<SettingsUiState> =
        combine(
            observeUserDataUseCase(),
            yandexTokensConfigured,
            selectedLanguage,
            speechModelUiState,
        ) { userData, areTokensConfigured, lang, speechModel ->

            if (areTokensConfigured == null) {
                return@combine SettingsUiState.Loading
            }

            SettingsUiState.Success(
                settings = UserEditableSettings(
                    colorPalette = userData.colorPalette,
                    darkThemeConfig = userData.darkThemeConfig,
                    voiceInputMode = userData.voiceInputMode,
                ),
                androidSpeechRecognizerAvailable =
                    androidSpeechRecognizerAvailable,
                yandexSpeechRecognizerAvailable =
                    yandexSpeechRecognizerAvailable,
                areYandexTokensConfigured = areTokensConfigured,
                lang = lang,
                speechModel = speechModel,
                speechLanguage = userData.speechLanguage,
            )
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(
                    5.seconds.inWholeMilliseconds
                ),
                initialValue = SettingsUiState.Loading,
            )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.OnColorPaletteChanged -> onColorPaletteChanged(event.palette)
            is SettingsEvent.OnDarkThemeConfigChanged -> onDarkThemeConfigChanged(event.config)
            is SettingsEvent.OnSpeechLanguageChanged -> {
                viewModelScope.launch { setSpeechLanguageUseCase(event.language) }
            }
            is SettingsEvent.OnVoiceInputModeChanged -> onVoiceInputModeChanged(event.mode)
            is SettingsEvent.OnYandexTokensChanged -> onYandexTokensChanged(event.iamToken, event.folderId)
            is SettingsEvent.OnLanguageSelected -> onLanguageSelected(event.language)

            SettingsEvent.OnSpeechModelDownloadClicked -> onSpeechModelDownloadClicked()

            SettingsEvent.OnSpeechModelCancelClicked -> onSpeechModelCancelClicked()

            SettingsEvent.OnSpeechModelDeleteClicked -> onSpeechModelDeleteClicked()
        }
    }

    private fun onLanguageSelected(language: AppLanguage) {
        setLanguageUseCase(language)
        selectedLanguage.value = language
    }

    private fun onColorPaletteChanged(palette: ColorPalette) {
        viewModelScope.launch {
            setColorPaletteUseCase(palette)
        }
    }

    private fun onDarkThemeConfigChanged(config: DarkThemeConfig) {
        viewModelScope.launch {
            setDarkThemeConfigUseCase(config)
        }
    }

    private fun onVoiceInputModeChanged(mode: VoiceInputMode) {
        val state = settingsUiState.value as? SettingsUiState.Success ?: return
        if (mode == VoiceInputMode.TINY_ASR && state.speechModel?.state != SpeechModelState.Installed) return
        viewModelScope.launch { setVoiceInputModeUseCase(mode) }
    }

    private fun onYandexTokensChanged(iamToken: String, folderId: String) {
        viewModelScope.launch {
            runCatching {
                setYandexTokensUseCase(iamToken, folderId)
            }.onSuccess {
                yandexTokensConfigured.value = true
                _effects.emit(SettingsEffect.ShowSuccess(R.string.settings_yandex_tokens_saved))
            }.onFailure {
                _effects.emit(SettingsEffect.ShowError(R.string.settings_yandex_tokens_save_error))
            }
        }
    }

    private fun onSpeechModelDownloadClicked() {
        val model = speechModel ?: return

        speechModelUseCase.download(model.id)
    }

    private fun onSpeechModelCancelClicked() {
        val model = speechModel ?: return

        speechModelUseCase.cancel(model.id)
    }

    private fun onSpeechModelDeleteClicked() {
        val model = speechModel ?: return

        val state = settingsUiState.value as? SettingsUiState.Success ?: return
        if (state.settings.voiceInputMode == VoiceInputMode.TINY_ASR ||
            state.speechModel?.state != SpeechModelState.Installed
        ) return

        viewModelScope.launch {
            try {
                speechModelUseCase.delete(model.id)

                _effects.emit(
                    SettingsEffect.ShowSuccess(
                        R.string.settings_speech_model_deleted
                    )
                )
            } catch (exception: IOException) {
                _effects.emit(
                    SettingsEffect.ShowError(
                        R.string.settings_speech_model_delete_error
                    )
                )
            }
        }
    }
}
