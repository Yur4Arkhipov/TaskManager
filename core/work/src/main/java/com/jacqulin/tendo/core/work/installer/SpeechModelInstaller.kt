package com.jacqulin.tendo.core.work.installer

import com.jacqulin.taskmanager.core.model.voice.SpeechAsset
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelNetworkException
import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelRemoteDataSource
import com.jacqulin.taskmanager.core.storage.speechmodel.SpeechModelStorage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechModelInstaller @Inject constructor(
    private val remoteDataSource: SpeechModelRemoteDataSource,
    private val storage: SpeechModelStorage,
) {

    // A cancelled worker can still be closing its output when the user retries.
    private val lock = Mutex()

    suspend fun install(model: SpeechModel, onProgress: suspend (Int) -> Unit) = lock.withLock {
        val missing = model.assets.filterNot { asset ->
            storage.isInstalled(asset.id, asset.sizeBytes) &&
                storage.verifyChecksum(asset.id, asset.sha256)
        }
        missing.forEach { storage.delete(it.id) }
        val total = missing.sumOf { it.sizeBytes }
        if (storage.getAvailableSpace() < total) throw SpeechModelInstallException.NotEnoughStorage()

        var completed = 0L
        var lastProgress = -1
        for (asset in missing) {
            download(asset) { bytes ->
                val progress = ((completed + bytes) * 100 / total).toInt().coerceAtMost(99)
                if (progress > lastProgress) {
                    onProgress(progress)
                    lastProgress = progress
                }
            }
            if (!storage.verifyChecksum(asset.id, asset.sha256)) {
                storage.delete(asset.id)
                throw SpeechModelInstallException.CorruptedFile()
            }
            completed += asset.sizeBytes
        }
        onProgress(100)
    }

    private suspend fun download(asset: SpeechAsset, onBytes: suspend (Long) -> Unit) {
        suspend fun from(url: String) {
            storage.writeModel(asset.id, asset.sizeBytes) { output ->
                remoteDataSource.download(url, output) { bytes, _ ->
                    if (bytes > asset.sizeBytes) throw SpeechModelInstallException.CorruptedFile()
                    onBytes(bytes)
                }
            }
        }

        try {
            from(asset.url)
        } catch (_: SpeechModelNetworkException) {
            // The mirror serves the same gzip file. Both sources use the same pinned checksum.
            from(asset.mirrorUrl)
        }
    }
}
