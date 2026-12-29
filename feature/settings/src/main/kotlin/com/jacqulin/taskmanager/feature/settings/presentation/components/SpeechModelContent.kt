package com.jacqulin.taskmanager.feature.settings.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jacqulin.taskmanager.core.model.voice.SpeechModelError
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.designsystem.R

@Composable
fun SpeechModelContent(
    state: SpeechModelState,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    when (state) {
        SpeechModelState.Checking -> {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SpeechModelState.NotInstalled -> {
            FilledTonalButton(
                onClick = onDownloadClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_speech_model_download
                    )
                )
            }
        }

        SpeechModelState.Queued -> {
            SpeechModelDownloading(
                progress = null,
                onCancelClick = onCancelClick,
            )
        }

        is SpeechModelState.Downloading -> {
            SpeechModelDownloading(
                progress = state.progress,
                onCancelClick = onCancelClick,
            )
        }

        SpeechModelState.Installed -> {
            SpeechModelInstalled(
                onDeleteClick = onDeleteClick,
            )
        }

        is SpeechModelState.Error -> {
            SpeechModelErrorContent(
                error = state.reason,
                onRetryClick = onDownloadClick,
            )
        }
    }
}

@Composable
private fun SpeechModelDownloading(
    progress: Int?,
    onCancelClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (progress != null) {
                    stringResource(
                        R.string.settings_speech_model_downloading,
                        progress,
                    )
                } else {
                    stringResource(
                        R.string.settings_speech_model_queued
                    )
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            TextButton(
                onClick = onCancelClick,
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_speech_model_cancel
                    )
                )
            }
        }

        if (progress != null) {
            LinearProgressIndicator(
                progress = {
                    (progress / 100f).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SpeechModelInstalled(
    onDeleteClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.settings_speech_model_installed
            ),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        TextButton(
            onClick = onDeleteClick,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
        ) {
            Text(
                text = stringResource(
                    R.string.settings_speech_model_delete
                )
            )
        }
    }
}

@Composable
private fun SpeechModelErrorContent(
    error: SpeechModelError,
    onRetryClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(error.toMessageRes()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )

        OutlinedButton(
            onClick = onRetryClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    R.string.settings_speech_model_retry
                )
            )
        }
    }
}

@StringRes
private fun SpeechModelError.toMessageRes(): Int =
    when (this) {
        SpeechModelError.NETWORK_ERROR ->
            R.string.settings_speech_error_network

        SpeechModelError.NOT_ENOUGH_STORAGE ->
            R.string.settings_speech_error_space

        SpeechModelError.CORRUPTED_FILE ->
            R.string.settings_speech_error_corrupted

        SpeechModelError.STORAGE_ERROR ->
            R.string.settings_speech_error_storage

        SpeechModelError.MODEL_NOT_FOUND,
        SpeechModelError.MISSING_MODEL_ID ->
            R.string.settings_speech_error_unavailable

        SpeechModelError.UNKNOWN ->
            R.string.settings_speech_error_unknown
    }
