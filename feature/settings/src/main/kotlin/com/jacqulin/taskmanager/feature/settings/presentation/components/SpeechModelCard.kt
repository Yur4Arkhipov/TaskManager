package com.jacqulin.taskmanager.feature.settings.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.jacqulin.taskmanager.core.designsystem.theme.TaskManagerTheme
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import com.jacqulin.taskmanager.core.model.voice.SpeechModelError
import com.jacqulin.taskmanager.core.model.voice.SpeechModelState
import com.jacqulin.taskmanager.feature.settings.presentation.model.SpeechModelUiState

@Composable
internal fun SpeechModelCard(
    uiState: SpeechModelUiState,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.state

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
            SpeechModelHeader(
                sizeBytes = uiState.model.sizeBytes,
            )

            SpeechModelContent(
                state = state,
                onDownloadClick = onDownloadClick,
                onCancelClick = onCancelClick,
                onDeleteClick = onDeleteClick,
            )
        }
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
                    id = "en-ru-uk",
                    languages = setOf(
                        SpeechLanguage.RUSSIAN,
                        SpeechLanguage.ENGLISH,
                    ),
                    url = "",
                    sizeBytes = 33_400_935L,
                    sha256 = "",
                    version = 1,
                ),
                state = state,
            ),
            onDownloadClick = {},
            onCancelClick = {},
            onDeleteClick = {},
        )
    }
}
