package com.jacqulin.tendo.core.work.installer

sealed class SpeechModelInstallException(
    message: String,
) : Exception(message) {

    class NotEnoughStorage :
        SpeechModelInstallException("Not enough storage space")

    class CorruptedFile :
        SpeechModelInstallException("Model file is corrupted")
}
