package com.jacqulin.taskmanager.core.model

import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage

data class UserData(
    val darkThemeConfig: DarkThemeConfig,
    val colorPalette: ColorPalette,
    val voiceInputMode: VoiceInputMode,
    val speechLanguage: SpeechLanguage = SpeechLanguage.RUSSIAN,
)
