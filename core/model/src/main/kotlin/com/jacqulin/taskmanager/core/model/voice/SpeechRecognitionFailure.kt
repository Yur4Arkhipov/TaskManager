package com.jacqulin.taskmanager.core.model.voice

/**
 * Represents the possible failure states reported by the speech recognition service.
 */
enum class SpeechRecognitionFailure {
    OfflineModelUnavailable,
    ServiceUnavailable,
    NoMatch,
    Network,
    AudioInput,
    PermissionDenied,
    ServiceBusy,
    TooManyRequests,
    UnsupportedLanguage,
    Unknown,
}

class SpeechRecognitionException(val reason: SpeechRecognitionFailure) : Exception(reason.name)
