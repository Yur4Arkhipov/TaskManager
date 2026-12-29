package com.jacqulin.taskmanager.core.model.voice

data class SpeechModel(
    val id: String,
    val languages: Set<SpeechLanguage>,
    val url: String,
    val sizeBytes: Long,
    val sha256: String,
    val version: Int,
)
