package com.jacqulin.taskmanager.core.network.speechmodel

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.OutputStream
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.net.ssl.SSLException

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
    ): Unit = withContext(Dispatchers.IO) {

        val request = Request.Builder()
            .url(url)
            .header("Accept-Encoding", "identity")
            .get()
            .build()

        val call = client.newCall(request)

        val cancellationWatcher = launch(
            start = CoroutineStart.UNDISPATCHED
        ) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }

        try {
            ensureActive()

            val response = networkCall {
                call.execute()
            }

            response.use {
                if (response.code != 200) {
                    throw SpeechModelNetworkException.Http(
                        code = response.code,
                        retryAfter = response.header("Retry-After"),
                    )
                }

                val body = response.body

                val totalBytes = body.contentLength()
                    .takeIf { it > 0 }

                val buffer = ByteArray(BUFFER_SIZE)
                var downloadedBytes = 0L

                body.byteStream().use { inputStream ->
                    while (true) {
                        ensureActive()

                        val bytesRead = networkCall {
                            inputStream.read(buffer)
                        }

                        if (bytesRead == -1) break

                        ensureActive()

                        outputStream.write(buffer, 0, bytesRead)

                        downloadedBytes += bytesRead

                        onProgress(downloadedBytes, totalBytes)
                    }
                }

                outputStream.flush()
            }
        } catch (exception: IOException) {
            ensureActive()
            throw exception
        } finally {
            cancellationWatcher.cancel()
        }
    }

    private inline fun <T> networkCall(
        block: () -> T,
    ): T {
        return try {
            block()
        } catch (exception: SocketTimeoutException) {
            throw SpeechModelNetworkException.Timeout(exception)
        } catch (exception: SSLException) {
            throw SpeechModelNetworkException.SecureConnection(exception)
        } catch (exception: IOException) {
            throw SpeechModelNetworkException.Connection(exception)
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
