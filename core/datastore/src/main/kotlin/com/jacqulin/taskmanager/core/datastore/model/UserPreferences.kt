package com.jacqulin.taskmanager.core.datastore.model

import com.jacqulin.taskmanager.core.model.ColorPalette
import com.jacqulin.taskmanager.core.model.DarkThemeConfig
import com.jacqulin.taskmanager.core.model.VoiceInputMode
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage

data class UserPreferences(
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
    val colorPalette: ColorPalette = ColorPalette.GREEN,
    val voiceInputMode: VoiceInputMode = VoiceInputMode.LIVE,
    val speechLanguage: SpeechLanguage = SpeechLanguage.RUSSIAN,
)
