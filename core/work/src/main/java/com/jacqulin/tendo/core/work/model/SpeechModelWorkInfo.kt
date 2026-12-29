package com.jacqulin.tendo.core.work.model

import androidx.work.WorkInfo
import com.jacqulin.tendo.core.work.SpeechModelWorkKeys

data class SpeechModelWorkInfo(
    val id: String,
    val state: String,
    val isFinished: Boolean,
    val runAttemptCount: Int,
    val progress: Int,
    val modelId: String?,
    val error: SpeechModelWorkError?,
)

internal fun WorkInfo.toSpeechModelWorkInfo(): SpeechModelWorkInfo =
    SpeechModelWorkInfo(
        id = id.toString(),
        state = state.name,
        isFinished = state.isFinished,
        runAttemptCount = runAttemptCount,
        progress = progress.getInt(
            SpeechModelWorkKeys.PROGRESS,
            0,
        ),
        modelId = outputData.getString(
            SpeechModelWorkKeys.MODEL_ID,
        ),
        error = outputData
            .getString(SpeechModelWorkKeys.ERROR_CODE)
            ?.let { code ->
                SpeechModelWorkError.entries
                    .find { it.name == code }
                    ?: SpeechModelWorkError.UNKNOWN
            },
    )
