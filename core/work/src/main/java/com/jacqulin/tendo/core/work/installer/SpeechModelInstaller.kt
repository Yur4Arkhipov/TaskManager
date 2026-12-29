package com.jacqulin.tendo.core.work.installer

import android.util.Log
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelRemoteDataSource
import com.jacqulin.taskmanager.core.storage.speechmodel.SpeechModelStorage
import javax.inject.Inject

class SpeechModelInstaller @Inject constructor(
    private val remoteDataSource: SpeechModelRemoteDataSource,
    private val storage: SpeechModelStorage,
) {

    suspend fun install(
        model: SpeechModel,
        onProgress: suspend (Int) -> Unit,
    ) {
        require(model.sizeBytes > 0)

        Log.d(TAG, "Installing model: ${model.id}")

        if (isModelValid(model)) {
            Log.d(TAG, "Model already installed")

            onProgress(100)
            return
        }

        // Удаляем остатки предыдущей неудачной загрузки
        storage.delete(model.id)

        if (storage.getAvailableSpace() < model.sizeBytes) {
            throw SpeechModelInstallException.NotEnoughStorage()
        }

        var lastProgress = -1

        storage.writeModel(
            modelId = model.id,
            expectedSize = model.sizeBytes,
        ) { outputStream ->

            remoteDataSource.download(
                url = model.url,
                outputStream = outputStream,
            ) { downloadedBytes, _ ->

                val progress = (
                        downloadedBytes * 100L / model.sizeBytes
                        ).coerceIn(0L, 99L).toInt()

                if (progress != lastProgress) {
                    lastProgress = progress

                    onProgress(progress)
                }
            }
        }

        Log.d(TAG, "Verifying model checksum")

        if (!storage.verifyChecksum(model.id, model.sha256)) {
            storage.delete(model.id)

            throw SpeechModelInstallException.CorruptedFile()
        }

        onProgress(100)

        Log.d(TAG, "Model installed successfully")
    }

    private suspend fun isModelValid(
        model: SpeechModel,
    ): Boolean =
        storage.isInstalled(
            modelId = model.id,
            expectedSize = model.sizeBytes,
        ) && storage.verifyChecksum(
            modelId = model.id,
            expectedSha256 = model.sha256,
        )

    private companion object {
        const val TAG = "SpeechModelInstaller"
    }
}
