package com.jacqulin.taskmanager.core.model.voice

sealed interface SpeechModelState {

    data object Checking : SpeechModelState

    data object NotInstalled : SpeechModelState

    data object Queued : SpeechModelState

    data class Downloading(
        val progress: Int,
    ) : SpeechModelState

    data object Installed : SpeechModelState

    data class Error(
        val reason: SpeechModelError,
    ) : SpeechModelState
}
