package com.jacqulin.taskmanager.feature.settings.presentation.model

import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState

data class SpeechModelUiState(
    val model: SpeechModel,
    val state: SpeechModelState = SpeechModelState.Checking,
)
