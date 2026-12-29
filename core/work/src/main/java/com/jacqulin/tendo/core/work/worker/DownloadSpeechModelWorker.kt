package com.jacqulin.tendo.core.work.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelNetworkException
import com.jacqulin.tendo.core.work.SpeechModelWorkKeys
import com.jacqulin.tendo.core.work.catalog.SpeechModelCatalog
import com.jacqulin.tendo.core.work.installer.SpeechModelInstallException
import com.jacqulin.tendo.core.work.installer.SpeechModelInstaller
import com.jacqulin.tendo.core.work.model.SpeechModelWorkError
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@HiltWorker
class DownloadSpeechModelWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val installer: SpeechModelInstaller,
    private val catalog: SpeechModelCatalog,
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

        val model = catalog.getById(modelId)
            ?: return failure(SpeechModelWorkError.MODEL_NOT_FOUND)

        try {
            installer.install(model) { progress ->
                setProgress(
                    workDataOf(
                        SpeechModelWorkKeys.PROGRESS to progress,
                    )
                )
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: SpeechModelInstallException.NotEnoughStorage) {
            return failure(SpeechModelWorkError.NOT_ENOUGH_STORAGE)
        } catch (exception: SpeechModelInstallException.CorruptedFile) {
            return failure(SpeechModelWorkError.CORRUPTED_FILE)
        } catch (exception: SpeechModelNetworkException) {
            Log.e(TAG, "Network error", exception)

            return handleNetworkError(exception)
        } catch (exception: IOException) {
            Log.e(TAG, "File operation failed", exception)

            return failure(SpeechModelWorkError.UNKNOWN)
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

    private fun retryOrFailure(
        error: SpeechModelWorkError,
    ): Result {
        return if (runAttemptCount < MAX_RETRIES) {
            Log.w(TAG, "Retrying download. Attempt: $runAttemptCount")

            Result.retry()
        } else {
            failure(error)
        }
    }

    private fun handleNetworkError(
        exception: SpeechModelNetworkException,
    ): Result {
        return when (exception) {
            is SpeechModelNetworkException.Timeout,
            is SpeechModelNetworkException.Connection -> {
                retryOrFailure(SpeechModelWorkError.NETWORK_ERROR)
            }

            is SpeechModelNetworkException.SecureConnection -> {
                failure(SpeechModelWorkError.NETWORK_ERROR)
            }

            is SpeechModelNetworkException.Http -> {
                when (exception.code) {
                    404 -> {
                        failure(SpeechModelWorkError.MODEL_NOT_FOUND)
                    }

                    408, 500, 502, 503, 504 -> {
                        if (exception.retryAfter != null) {
                            failure(SpeechModelWorkError.NETWORK_ERROR)
                        } else {
                            retryOrFailure(SpeechModelWorkError.NETWORK_ERROR)
                        }
                    }

                    429 -> {
                        if (exception.retryAfter != null) {
                            failure(SpeechModelWorkError.NETWORK_ERROR)
                        } else {
                            retryOrFailure(SpeechModelWorkError.NETWORK_ERROR)
                        }
                    }

                    else -> {
                        failure(SpeechModelWorkError.NETWORK_ERROR)
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "SpeechModelWorker"

        const val MAX_RETRIES = 3
    }
}
