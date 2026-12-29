package com.jacqulin.tendo.core.work.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jacqulin.tendo.core.work.SpeechModelWorkKeys
import com.jacqulin.tendo.core.work.installer.SpeechModelInstaller
import com.jacqulin.tendo.core.work.model.SpeechModelWorkError
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@HiltWorker
class DownloadSpeechModelWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val installer: SpeechModelInstaller
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "Download started")
        Log.d(TAG, "ID: $id")
        Log.d(TAG, "Attempt: $runAttemptCount")

        val modelId = inputData
            .getString(SpeechModelWorkKeys.MODEL_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return failure(
                SpeechModelWorkError.MISSING_MODEL_ID
            )

        Log.d(TAG, "Model ID: $modelId")

        if (modelId != "en-ru-uk") {
            return failure(SpeechModelWorkError.MODEL_NOT_FOUND)
        }

        installer.install(modelId) { progress ->
            setProgress(
                workDataOf(
                    SpeechModelWorkKeys.PROGRESS to progress,
                )
            )

            Log.d(TAG, "Download progress: $progress%")
        }

        Log.d(TAG, "Download completed")

        return Result.success(
            workDataOf(
                SpeechModelWorkKeys.MODEL_ID to modelId,
            )
        )
    }

    private fun failure(
        error: SpeechModelWorkError,
    ): Result {
        return Result.failure(
            workDataOf(
                SpeechModelWorkKeys.ERROR_CODE to error.name,
            )
        )
    }

    private companion object {
        const val TAG = "SpeechModelWorker"
    }
}
