package com.jacqulin.taskmanager.feature.settings.presentation.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jacqulin.taskmanager.core.designsystem.component.AppSnackbar
import com.jacqulin.taskmanager.core.designsystem.component.AppSnackbarVisuals
import com.jacqulin.taskmanager.core.designsystem.theme.TaskManagerTheme
import com.jacqulin.taskmanager.core.model.AppLanguage
import com.jacqulin.taskmanager.core.model.AppSnackbarType
import com.jacqulin.taskmanager.core.model.ColorPalette
import com.jacqulin.taskmanager.core.model.DarkThemeConfig
import com.jacqulin.taskmanager.core.model.VoiceInputMode
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.designsystem.R
import com.jacqulin.taskmanager.feature.settings.presentation.components.ColorPaletteRow
import com.jacqulin.taskmanager.feature.settings.presentation.components.LanguageSelector
import com.jacqulin.taskmanager.feature.settings.presentation.components.ProviderConfigFields
import com.jacqulin.taskmanager.feature.settings.presentation.components.SettingsSectionCard
import com.jacqulin.taskmanager.feature.settings.presentation.components.SpeechModelCard
import com.jacqulin.taskmanager.feature.settings.presentation.components.ThemeSchemeRow
import com.jacqulin.taskmanager.feature.settings.presentation.components.TokenTextField
import com.jacqulin.taskmanager.feature.settings.presentation.components.VoiceProviderOptionCard
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsEffect
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsEvent
import com.jacqulin.taskmanager.feature.settings.presentation.model.SettingsUiState
import com.jacqulin.taskmanager.feature.settings.presentation.model.UserEditableSettings
import com.jacqulin.taskmanager.feature.settings.presentation.viewmodels.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateToTags: () -> Unit = {},
) {
    val settingsUiState by viewModel.settingsUiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val savedMessage = stringResource(R.string.settings_yandex_tokens_saved)
    val errorMessage = stringResource(R.string.settings_yandex_tokens_save_error)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSuccess ->  {
                    snackbarHostState.showSnackbar(
                        AppSnackbarVisuals(
                            message = savedMessage,
                            type = AppSnackbarType.SUCCESS
                        )
                    )
                }
                is SettingsEffect.ShowError -> {
                    snackbarHostState.showSnackbar(
                        AppSnackbarVisuals(
                            message = errorMessage,
                            type = AppSnackbarType.ERROR
                        )
                    )
                }
            }
        }
    }

    SettingsScreen(
        titleRes = R.string.settings_title,
        settingsUiState = settingsUiState,
        snackbarHostState = snackbarHostState,
        onChangeDarkThemeConfig = { darkThemeConfig ->
            viewModel.onEvent(SettingsEvent.OnDarkThemeConfigChanged(darkThemeConfig))
        },
        onChangeColorPalette = { colorPalette ->
            viewModel.onEvent(SettingsEvent.OnColorPaletteChanged(colorPalette))
        },
        onChangeVoiceInputMode = { mode ->
            viewModel.onEvent(SettingsEvent.OnVoiceInputModeChanged(mode))
        },
        onYandexTokensChanged = { iamToken, folderId ->
            viewModel.onEvent(SettingsEvent.OnYandexTokensChanged(iamToken, folderId))
        },
        onNavigateToTags = onNavigateToTags,
        onLangChanged =  { language ->
            viewModel.onEvent(SettingsEvent.OnLanguageSelected(language))
        },
        onSpeechLanguage = { viewModel.onEvent(SettingsEvent.OnSpeechLanguageChanged(it)) },
        onSpeechModelDownload = {
            viewModel.onEvent(
                SettingsEvent.OnSpeechModelDownloadClicked
            )
        },
        onSpeechModelCancel = {
            viewModel.onEvent(
                SettingsEvent.OnSpeechModelCancelClicked
            )
        },
        onSpeechModelDelete = {
            viewModel.onEvent(
                SettingsEvent.OnSpeechModelDeleteClicked
            )
        },
    )
}

@Composable
fun SettingsScreen(
    @StringRes titleRes: Int,
    settingsUiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onChangeDarkThemeConfig: (darkThemeConfig: DarkThemeConfig) -> Unit,
    onChangeColorPalette: (colorPalette: ColorPalette) -> Unit,
    onChangeVoiceInputMode: (VoiceInputMode) -> Unit,
    onYandexTokensChanged: (String, String) -> Unit,
    onNavigateToTags: () -> Unit = {},
    onLangChanged: (AppLanguage) -> Unit = {},
    onSpeechLanguage: (SpeechLanguage) -> Unit = {},
    onSpeechModelDownload: () -> Unit = {},
    onSpeechModelCancel: () -> Unit = {},
    onSpeechModelDelete: () -> Unit = {},
) {
    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                snackbar = { data ->
                    AppSnackbar(data = data)
                }
            )
        }
    ) { paddingValues ->
        when (settingsUiState) {
            SettingsUiState.Loading -> { }
            is SettingsUiState.Success -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 12.dp)
                        .padding(top = 12.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    item {
                        SettingsSectionCard(
                            title = stringResource(R.string.settings_theme),
                            content = {
                                ThemeSchemeRow(
                                    selectedThemeConfig = settingsUiState.settings.darkThemeConfig,
                                    onThemeConfigChanged = onChangeDarkThemeConfig
                                )
                            }
                        )
                    }

                    item {
                        SettingsSectionCard(
                            title = stringResource(R.string.settings_color_scheme),
                            content = {
                                ColorPaletteRow(
                                    selectedPalette = settingsUiState.settings.colorPalette,
                                    onPaletteSelected = onChangeColorPalette
                                )
                            }
                        )
                    }

                    item {
                        SettingsSectionCard(
                            title = stringResource(R.string.settings_language),
                            content = {
                                LanguageSelector(
                                    selectedLanguage = settingsUiState.lang,
                                    onLanguageSelected = onLangChanged
                                )
                            }
                        )
                    }

                    item {
                        SettingsSectionCard(
                            title = stringResource(R.string.settings_tags),
                            modifier = Modifier
                                .clip(CardDefaults.shape)
                                .clickable(
                                onClick = onNavigateToTags
                            ),
                            content = {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_tag_management),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        painter = painterResource(R.drawable.keyboard_arrow_right),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                    }

                    item {
                        var isVoiceInputExpanded by remember { mutableStateOf(false) }

                        SettingsSectionCard(
                            title = stringResource(R.string.settings_voice_input),
                            isExpanded = isVoiceInputExpanded,
                            onToggleExpanded = { isVoiceInputExpanded = !isVoiceInputExpanded },
                            infoText = settingsUiState.speechModel?.let {
                                stringResource(R.string.settings_voice_input_hint)
                            },
                            content = {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    val currentMode = settingsUiState.settings.voiceInputMode
                                    val isSystemVoiceInputSelected = currentMode == VoiceInputMode.LIVE
                                    val isYandexVoiceInputSelected = currentMode == VoiceInputMode.YANDEX_SPEECH
                                    val installed = settingsUiState.speechModel?.state == SpeechModelState.Installed
                                    val modes = VoiceInputMode.entries.filter {
                                        it != VoiceInputMode.TINY_ASR || installed || currentMode == it
                                    }
                                    modes.forEachIndexed { index, mode ->
                                        val isSelected = currentMode == mode
                                        VoiceProviderOptionCard(
                                            title = getVoiceModeTitle(mode),
                                            subtitle = getVoiceModeSubtitle(mode),
                                            selected = isSelected,
                                            onClick = { onChangeVoiceInputMode(mode) }
                                        )

                                        if (isSelected) {
                                            ProviderConfigFields(
                                                voiceInputMode = mode,
                                                onYandexTokensChanged = onYandexTokensChanged,
                                                areYandexTokensConfigured = settingsUiState.areYandexTokensConfigured,
                                            )
                                        }

                                        if (index < modes.size - 1) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }

                                    settingsUiState.speechModel?.let { speechModel ->
                                        Spacer(modifier = Modifier.height(12.dp))

                                        SpeechModelCard(
                                            language = settingsUiState.speechLanguage,
                                            selected = currentMode == VoiceInputMode.TINY_ASR,
                                            onLanguage = onSpeechLanguage,
                                            uiState = speechModel,
                                            onDownloadClick = onSpeechModelDownload,
                                            onCancelClick = onSpeechModelCancel,
                                            onDeleteClick = onSpeechModelDelete,
                                        )
                                    }

                                    if (!settingsUiState.androidSpeechRecognizerAvailable && isSystemVoiceInputSelected) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_info),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.width(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.voice_recognizer_unavailable_warning),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    if (!settingsUiState.yandexSpeechRecognizerAvailable && isYandexVoiceInputSelected) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_info),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.width(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.voice_recognizer_yandex_unavailable_warning),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun getVoiceModeTitle(mode: VoiceInputMode): String =
    when (mode) {
        VoiceInputMode.TINY_ASR -> stringResource(R.string.voice_mode_tiny)
        VoiceInputMode.LIVE -> stringResource(R.string.voice_mode_live)
        VoiceInputMode.YANDEX_SPEECH -> stringResource(R.string.voice_mode_yandex_speech)
    }

@Composable
private fun getVoiceModeSubtitle(mode: VoiceInputMode): String =
    when (mode) {
        VoiceInputMode.TINY_ASR -> stringResource(R.string.voice_mode_tiny_subtitle)
        VoiceInputMode.LIVE -> stringResource(R.string.voice_mode_live_subtitle)
        VoiceInputMode.YANDEX_SPEECH -> stringResource(R.string.voice_mode_yandex_subtitle)
    }

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    TaskManagerTheme {
        SettingsScreen(
            titleRes = R.string.settings_title,
            settingsUiState = SettingsUiState.Success(
                settings = UserEditableSettings(
                    colorPalette = ColorPalette.GREEN,
                    darkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
                    voiceInputMode = VoiceInputMode.LIVE,
                ),
                androidSpeechRecognizerAvailable = true,
            ),
            snackbarHostState = SnackbarHostState(),
            onChangeDarkThemeConfig = {},
            onChangeColorPalette = {},
            onChangeVoiceInputMode = {},
            onYandexTokensChanged = { _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreviewSpeechRecognizerUnavailable() {
    TaskManagerTheme {
        SettingsScreen(
            titleRes = R.string.settings_title,
            settingsUiState = SettingsUiState.Success(
                settings = UserEditableSettings(
                    colorPalette = ColorPalette.GREEN,
                    darkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
                    voiceInputMode = VoiceInputMode.LIVE,
                ),
                androidSpeechRecognizerAvailable = false,
            ),
            snackbarHostState = SnackbarHostState(),
            onChangeDarkThemeConfig = {},
            onChangeColorPalette = {},
            onChangeVoiceInputMode = {},
            onYandexTokensChanged = { _, _ -> },
        )
    }
}

@Preview(
    showBackground = true
)
@Composable
fun TokenTextFieldPreview() {
    TaskManagerTheme {
        TokenTextField(
            value = "token",
            onValueChange = { },
            placeholder = R.string.yandex_iam_token_label,
        )
    }
}
