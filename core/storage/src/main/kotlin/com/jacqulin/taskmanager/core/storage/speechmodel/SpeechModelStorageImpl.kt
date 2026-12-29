package com.jacqulin.taskmanager.core.storage.speechmodel

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest
import javax.inject.Inject

internal class SpeechModelStorageImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeechModelStorage {

    override suspend fun getAvailableSpace(): Long =
        withContext(Dispatchers.IO) {
            getModelsDirectory().usableSpace
        }

    override suspend fun delete(
        modelId: String,
    ): Unit = withContext(Dispatchers.IO) {
        val file = modelFile(modelId)

        if (file.exists() && !file.delete()) {
            throw IOException("Cannot delete model: $modelId")
        }
    }

    override suspend fun writeModel(
        modelId: String,
        expectedSize: Long,
        write: suspend (OutputStream) -> Unit,
    ): Unit = withContext(Dispatchers.IO) {
        require(expectedSize > 0)

        val file = modelFile(modelId)

        try {
            file.outputStream().buffered().use { outputStream ->
                write(outputStream)
            }

            ensureActive()

            if (file.length() != expectedSize) {
                throw IOException("Invalid model file size")
            }
        } catch (exception: Exception) {
            if (file.exists() && !file.delete()) {
                exception.addSuppressed(
                    IOException("Cannot delete incomplete model")
                )
            }

            throw exception
        }
    }

    override suspend fun getModelFile(
        modelId: String,
    ): File = withContext(Dispatchers.IO) {
        modelFile(modelId)
    }

    override suspend fun isInstalled(
        modelId: String,
        expectedSize: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        val file = modelFile(modelId)

        expectedSize > 0 &&
                file.isFile &&
                file.length() == expectedSize
    }

    private fun modelFile(modelId: String): File {
        require(MODEL_ID_PATTERN.matches(modelId)) {
            "Invalid model ID: $modelId"
        }

        return File(
            getModelsDirectory(),
            if (modelId == "silero_vad") "silero_vad.onnx.gz" else "$modelId$MODEL_EXTENSION",
        )
    }

    private fun getModelsDirectory(): File {
        val directory = File(
            context.noBackupFilesDir,
            DIRECTORY_NAME,
        )

        if (!directory.isDirectory &&
            !directory.mkdirs() &&
            !directory.isDirectory
        ) {
            throw IOException("Cannot create speech models directory")
        }

        return directory
    }

    override suspend fun verifyChecksum(
        modelId: String,
        expectedSha256: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val file = modelFile(modelId)

        if (!file.isFile) {
            return@withContext false
        }

        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)

        file.inputStream().use { inputStream ->
            while (true) {
                ensureActive()

                val bytesRead = inputStream.read(buffer)

                if (bytesRead == -1) break

                digest.update(buffer, 0, bytesRead)
            }
        }

        val actualSha256 = digest.digest().toHexString()

        actualSha256.equals(
            expectedSha256,
            ignoreCase = true,
        )
    }

    private companion object {
        const val DIRECTORY_NAME = "speech_models"
        const val MODEL_EXTENSION = ".tzf.gz"

        val MODEL_ID_PATTERN = Regex("[a-z0-9_-]+")
    }
}
