package com.jacqulin.taskmanager.core.data.repository.speechmodel

import com.jacqulin.core.tendo.speech.OfflineDictation
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelError
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.core.storage.speechmodel.SpeechModelStorage
import com.jacqulin.tendo.core.work.catalog.SpeechModelCatalog
import com.jacqulin.tendo.core.work.model.SpeechModelWorkInfo
import com.jacqulin.tendo.core.work.scheduler.SpeechModelDownloadScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import java.io.IOException
import javax.inject.Inject

internal class SpeechModelRepositoryImpl @Inject constructor(
    private val catalog: SpeechModelCatalog,
    private val scheduler: SpeechModelDownloadScheduler,
    private val storage: SpeechModelStorage,
) : SpeechModelRepository {

    private val storageRevision = MutableStateFlow(0L)

    override fun getAvailableModels(): List<SpeechModel> =
        if (OfflineDictation.isSupported) catalog.getAll() else emptyList()

    override fun getModelByLanguage(
        language: SpeechLanguage,
    ): SpeechModel? =
        if (OfflineDictation.isSupported) catalog.getByLanguage(language) else null

    override fun download(modelId: String) {
        scheduler.enqueue(modelId)
    }

    override fun cancelDownload(modelId: String) {
        scheduler.cancel(modelId)
    }

    override suspend fun isInstalled(
        modelId: String,
    ): Boolean {
        val model = catalog.getById(modelId)
            ?: return false

        return model.assets.all { asset ->
            storage.isInstalled(asset.id, asset.sizeBytes) && storage.verifyChecksum(asset.id, asset.sha256)
        }
    }

    override suspend fun delete(modelId: String) {
        val model = catalog.getById(modelId) ?: return
        try {
            model.assets.forEach { storage.delete(it.id) }
        } finally {
            storageRevision.update { it + 1 }
        }
    }

    override fun observeModelState(
        modelId: String,
    ): Flow<SpeechModelState> =
        combine(
            scheduler.observe(modelId),
            storageRevision,
        ) { works, _ ->
            resolveState(modelId, works)
        }
            .onStart {
                emit(SpeechModelState.Checking)
            }
            .distinctUntilChanged()

    private suspend fun resolveState(
        modelId: String,
        works: List<SpeechModelWorkInfo>,
    ): SpeechModelState {

        val model = catalog.getById(modelId)
            ?: return SpeechModelState.Error(
                SpeechModelError.MODEL_NOT_FOUND
            )

        val activeWork = works.firstOrNull {
            !it.isFinished
        }

        if (activeWork != null) {
            return when (activeWork.state) {
                "RUNNING" -> SpeechModelState.Downloading(
                    progress = activeWork.progress,
                )

                else -> SpeechModelState.Queued
            }
        }

        return try {
            val complete = model.assets.all { storage.isInstalled(it.id, it.sizeBytes) }
            if (complete) {
                val isValid = model.assets.all { storage.verifyChecksum(it.id, it.sha256) }
                return if (isValid) {
                    SpeechModelState.Installed
                } else {
                    SpeechModelState.Error(
                        SpeechModelError.CORRUPTED_FILE
                    )
                }
            }

            val failedWork = works.singleOrNull {
                it.state == "FAILED"
            }

            if (failedWork != null && works.size == 1) {
                SpeechModelState.Error(
                    failedWork.error ?: SpeechModelError.UNKNOWN
                )
            } else {
                SpeechModelState.NotInstalled
            }
        } catch (exception: IOException) {
            SpeechModelState.Error(
                SpeechModelError.STORAGE_ERROR
            )
        }
    }
}
