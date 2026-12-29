package com.jacqulin.taskmanager.core.domain.voice

import com.jacqulin.taskmanager.core.data.repository.speechmodel.SpeechModelRepository
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SpeechModelUseCase @Inject constructor(
    private val repository: SpeechModelRepository,
) {

    fun getAvailableModels(): List<SpeechModel> =
        repository.getAvailableModels()

    fun getModelByLanguage(
        language: SpeechLanguage,
    ): SpeechModel? =
        repository.getModelByLanguage(language)

    fun observe(
        modelId: String,
    ): Flow<SpeechModelState> =
        repository.observeModelState(modelId)

    fun download(modelId: String) =
        repository.download(modelId)

    fun cancel(modelId: String) =
        repository.cancelDownload(modelId)

    suspend fun delete(modelId: String) =
        repository.delete(modelId)

    suspend fun isInstalled(modelId: String): Boolean =
        repository.isInstalled(modelId)
}
