package com.jacqulin.taskmanager.core.model.voice

data class SpeechModel(
    val languages: Set<SpeechLanguage>,
    val recognizer: SpeechAsset,
    val vad: SpeechAsset,
    val version: Int,
) {
    val id: String get() = recognizer.id
    val assets = listOf(recognizer, vad)
    val downloadBytes: Long get() = recognizer.sizeBytes + vad.sizeBytes
}

data class SpeechAsset(
    val id: String,
    val url: String,
    val mirrorUrl: String,
    val sizeBytes: Long,
    val sha256: String,
)
