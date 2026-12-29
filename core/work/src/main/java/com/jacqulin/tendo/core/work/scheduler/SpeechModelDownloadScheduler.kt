package com.jacqulin.tendo.core.work.scheduler

import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.jacqulin.tendo.core.work.SpeechModelWorkKeys
import com.jacqulin.tendo.core.work.model.SpeechModelWorkInfo
import com.jacqulin.tendo.core.work.model.toSpeechModelWorkInfo
import com.jacqulin.tendo.core.work.worker.DownloadSpeechModelWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechModelDownloadScheduler @Inject constructor(
    private val workManager: WorkManager,
) {

    fun enqueue(modelId: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val inputData = workDataOf(
            SpeechModelWorkKeys.MODEL_ID to modelId,
        )

        val request =
            OneTimeWorkRequestBuilder<DownloadSpeechModelWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10,
                    TimeUnit.SECONDS,
                )
                .build()

        Log.d(TAG, "Request ID: ${request.id}")

        workManager.enqueueUniqueWork(
            workName(modelId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun observe(modelId: String): Flow<List<SpeechModelWorkInfo>> =
        workManager
            .getWorkInfosForUniqueWorkFlow(workName(modelId))
            .map { workInfos ->
                workInfos.map { it.toSpeechModelWorkInfo() }
            }

    fun cancel(modelId: String) {
        workManager.cancelUniqueWork(
            workName(modelId)
        )
    }

    fun observeActiveWork(
        modelId: String,
    ): Flow<SpeechModelWorkInfo?> =
        observe(modelId)
            .map { works ->
                works.firstOrNull { !it.isFinished }
            }
            .distinctUntilChanged()

    private fun workName(modelId: String): String =
        "${DOWNLOAD_WORK_NAME}_$modelId"

    private companion object {
        const val TAG = "SpeechModelScheduler"
        const val DOWNLOAD_WORK_NAME = "download_speech_model"
    }
}