package com.jacqulin.core.tendo.speech

internal object SpeechNativeBridge {

    init {
        System.loadLibrary("tendo_speech")
    }

    external fun version(): Int

    external fun openSession(model: String, vad: String, language: String): Long
    external fun pushSamples(handle: Long, samples: ShortArray): ByteArray
    external fun finishSession(handle: Long): ByteArray
    external fun closeSession(handle: Long)
}
