package com.jacqulin.taskmanager.core.network.speechmodel

import java.io.IOException

sealed class SpeechModelNetworkException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause) {

    class Http(
        val code: Int,
        val retryAfter: String? = null,
    ) : SpeechModelNetworkException(
        message = "HTTP error: $code",
    )

    class Connection(
        cause: IOException,
    ) : SpeechModelNetworkException(
        message = "Network connection failed",
        cause = cause,
    )

    class Timeout(
        cause: IOException,
    ) : SpeechModelNetworkException(
        message = "Connection timeout",
        cause = cause,
    )

    class SecureConnection(
        cause: IOException,
    ) : SpeechModelNetworkException(
        message = "Secure connection failed",
        cause = cause,
    )
}
