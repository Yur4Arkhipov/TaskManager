package com.jacqulin.taskmanager.core.data.repository

import com.jacqulin.taskmanager.core.data.model.YandexTokens
import com.jacqulin.taskmanager.core.model.ColorPalette
import com.jacqulin.taskmanager.core.model.DarkThemeConfig
import com.jacqulin.taskmanager.core.model.UserData
import com.jacqulin.taskmanager.core.model.VoiceInputMode
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import kotlinx.coroutines.flow.Flow

interface UserDataRepository {
    /**
     * Stream of [UserData]
     */
    val userData: Flow<UserData>

    /**
     * Sets the desired theme
     */
    suspend fun setDarkThemeConfig(config: DarkThemeConfig)

    /**
     * Sets the desired color palette
     */
    suspend fun setColorPalette(palette: ColorPalette)

    /**
     * Sets preferred voice input mode
     */
    suspend fun setVoiceInputMode(mode: VoiceInputMode)

    suspend fun setSpeechLanguage(language: SpeechLanguage)

    /**
     * Sets Yandex tokens
     */
    suspend fun setYandexTokens(iamToken: String, folderId: String)

    /**
     * Returns Yandex tokens
     */
    suspend fun getYandexTokens(): YandexTokens

    suspend fun areYandexTokensConfigured(): Boolean
}
