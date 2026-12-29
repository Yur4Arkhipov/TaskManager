package com.jacqulin.taskmanager.feature.settings.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jacqulin.taskmanager.designsystem.R

@Composable
fun SpeechModelHeader(
    sizeBytes: Long,
) {
    val context = LocalContext.current

    val formattedSize = Formatter.formatShortFileSize(
        context,
        sizeBytes,
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(
                R.string.settings_speech_model_title
            ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = stringResource(
                R.string.settings_speech_model_description,
                formattedSize,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
