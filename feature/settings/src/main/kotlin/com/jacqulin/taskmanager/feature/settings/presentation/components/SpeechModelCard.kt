package com.jacqulin.taskmanager.feature.settings.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.jacqulin.taskmanager.core.designsystem.theme.TaskManagerTheme
import com.jacqulin.taskmanager.core.model.voice.SpeechAsset
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelError
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.designsystem.R
import com.jacqulin.taskmanager.feature.settings.presentation.model.SpeechModelUiState

@Composable
internal fun SpeechModelCard(
    uiState: SpeechModelUiState,
    selected: Boolean,
    language: SpeechLanguage,
    onLanguage: (SpeechLanguage) -> Unit,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.state
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state != SpeechModelState.Installed) {
                SpeechModelHeader(sizeBytes = uiState.model.downloadBytes)
            }

            Column {
                Text(stringResource(R.string.tiny_language), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.model.languages.forEach { option ->
                        val label = if (option == SpeechLanguage.RUSSIAN) R.string.tiny_ru else R.string.tiny_en
                        FilterChip(
                            selected = option == language,
                            onClick = { onLanguage(option) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }

            SpeechModelContent(
                state = state,
                onDownloadClick = onDownloadClick,
                onCancelClick = onCancelClick,
                onDeleteClick = { confirmDelete = true },
            )
        }
    }

    if (confirmDelete && state == SpeechModelState.Installed) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.tiny_delete_title)) },
            text = { Text(stringResource(if (selected) R.string.tiny_select_other else R.string.tiny_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (!selected) onDeleteClick()
                }) {
                    Text(stringResource(if (selected) android.R.string.ok else R.string.settings_speech_model_delete))
                }
            },
            dismissButton = {
                if (!selected) {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            },
        )
    }
}

private class SpeechModelPreviewProvider :
    PreviewParameterProvider<SpeechModelState> {

    override val values = sequenceOf(
        SpeechModelState.Checking,
        SpeechModelState.NotInstalled,
        SpeechModelState.Queued,
        SpeechModelState.Downloading(45),
        SpeechModelState.Installed,
        SpeechModelState.Error(
            SpeechModelError.NETWORK_ERROR
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun SpeechModelCardPreview(
    @PreviewParameter(SpeechModelPreviewProvider::class)
    state: SpeechModelState,
) {
    TaskManagerTheme {
        SpeechModelCard(
            modifier = Modifier.padding(16.dp),
            uiState = SpeechModelUiState(
                model = SpeechModel(
                    languages = setOf(
                        SpeechLanguage.RUSSIAN,
                        SpeechLanguage.ENGLISH,
                    ),
                    recognizer = SpeechAsset("en-ru-uk", "", "", 33_400_935L, ""),
                    vad = SpeechAsset("silero_vad", "", "", 1_936_861L, ""),
                    version = 1,
                ),
                state = state,
            ),
            selected = false,
            language = SpeechLanguage.RUSSIAN,
            onLanguage = {},
            onDownloadClick = {},
            onCancelClick = {},
            onDeleteClick = {},
        )
    }
}
