package com.jacqulin.taskmanager.core.storage.speechmodel

import java.io.File
import java.io.OutputStream

interface SpeechModelStorage {

    suspend fun isInstalled(
        modelId: String,
        expectedSize: Long,
    ): Boolean

    suspend fun getModelFile(
        modelId: String,
    ): File

    suspend fun writeModel(
        modelId: String,
        expectedSize: Long,
        write: suspend (OutputStream) -> Unit,
    )

    suspend fun delete(
        modelId: String,
    )

    suspend fun getAvailableSpace(): Long

    suspend fun verifyChecksum(
        modelId: String,
        expectedSha256: String,
    ): Boolean
}
