package com.jacqulin.taskmanager.core.data.repository.speechmodel

import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import kotlinx.coroutines.flow.Flow

interface SpeechModelRepository {

    fun getAvailableModels(): List<SpeechModel>

    fun getModelByLanguage(
        language: SpeechLanguage,
    ): SpeechModel?

    fun observeModelState(
        modelId: String,
    ): Flow<SpeechModelState>

    fun download(modelId: String)

    fun cancelDownload(modelId: String)

    suspend fun delete(modelId: String)

    suspend fun isInstalled(modelId: String): Boolean
}
