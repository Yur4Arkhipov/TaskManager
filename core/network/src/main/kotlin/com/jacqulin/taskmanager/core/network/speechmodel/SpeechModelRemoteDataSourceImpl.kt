package com.jacqulin.taskmanager.core.network.speechmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

internal class SpeechModelRemoteDataSourceImpl @Inject constructor(
    private val client: OkHttpClient,
) : SpeechModelRemoteDataSource {

    override suspend fun download(
        url: String,
        outputStream: OutputStream,
        onProgress: suspend (
            downloadedBytes: Long,
            totalBytes: Long?,
        ) -> Unit,
    ) = withContext(Dispatchers.IO) {

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }

            val body = response.body

            val totalBytes = body.contentLength()
                .takeIf { it > 0 }

            val buffer = ByteArray(BUFFER_SIZE)

            var downloadedBytes = 0L

            body.byteStream().use { inputStream ->
                while (true) {
                    ensureActive()

                    val bytesRead = inputStream.read(buffer)

                    if (bytesRead == -1) break

                    outputStream.write(buffer, 0, bytesRead)

                    downloadedBytes += bytesRead

                    onProgress(downloadedBytes, totalBytes)
                }
            }

            outputStream.flush()
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
