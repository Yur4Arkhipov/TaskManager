package com.jacqulin.taskmanager.core.network.speechmodel

import java.io.OutputStream

interface SpeechModelRemoteDataSource {

    suspend fun download(
        url: String,
        outputStream: OutputStream,
        onProgress: suspend (
            downloadedBytes: Long,
            totalBytes: Long?,
        ) -> Unit,
    )
}
