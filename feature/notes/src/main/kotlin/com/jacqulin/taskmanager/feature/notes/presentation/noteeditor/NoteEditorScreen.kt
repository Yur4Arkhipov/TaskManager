package com.jacqulin.taskmanager.feature.notes.presentation.noteeditor

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil3.compose.AsyncImage
import com.jacqulin.taskmanager.core.designsystem.component.CenterAlignedAppBar
import com.jacqulin.taskmanager.core.designsystem.component.VoiceErrorOverlay
import com.jacqulin.taskmanager.core.designsystem.component.VoiceProcessingOverlay
import com.jacqulin.taskmanager.core.designsystem.component.VoiceRecordingOverlay
import com.jacqulin.taskmanager.core.designsystem.component.VoiceSuccessOverlay
import com.jacqulin.taskmanager.core.designsystem.theme.TaskManagerTheme
import com.jacqulin.taskmanager.designsystem.R
import com.jacqulin.taskmanager.feature.notes.presentation.noteeditor.components.ImagePickerButton
import com.jacqulin.taskmanager.feature.notes.presentation.noteeditor.components.NoteContentField
import com.jacqulin.taskmanager.feature.notes.presentation.noteeditor.components.NoteTitleField

@Composable
fun NoteEditorScreen(
    noteId: Int? = null,
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    BackHandler(enabled = uiState.voiceState is VoiceState.Recording) {
        viewModel.cancelRecordingIfActive()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.cancelRecordingIfActive()
    }

    var cameraSessionUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(NoteEditorEvent.ImageSelected(uri))
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraSessionUri
        if (uri != null) {
            if (success) {
                viewModel.onEvent(NoteEditorEvent.ImageSelected(uri))
            } else {
                viewModel.onEvent(NoteEditorEvent.CameraCancelled(uri))
            }
        }
        cameraSessionUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onEvent(NoteEditorEvent.CameraPermissionGranted)
        } else {
            viewModel.onEvent(NoteEditorEvent.CameraPermissionDenied)
        }
    }

    val voicePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onEvent(NoteEditorEvent.VoicePermissionGranted)
        } else {
            viewModel.onEvent(NoteEditorEvent.VoicePermissionDenied)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NoteEditorEffect.LaunchGallery -> {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
                is NoteEditorEffect.LaunchCamera -> {
                    cameraSessionUri = effect.uri
                    cameraLauncher.launch(effect.uri)
                }
                NoteEditorEffect.RequestCameraPermission -> {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
                NoteEditorEffect.RequestVoicePermission -> {
                    voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                NoteEditorEffect.NavigateBack -> {
                    onBack()
                }
                is NoteEditorEffect.ShowError -> {
                    Toast.makeText(context, effect.messageResId, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val screenTitleRes = if (noteId == null) R.string.notes_add_note else R.string.notes_edit_note
    val imageModel = if (uiState.isImageRemoved) null else uiState.selectedImageUri ?: uiState.imagePath

    Scaffold(
        topBar = {
            CenterAlignedAppBar(
                titleRes = screenTitleRes,
                navigationIcon = painterResource(R.drawable.ic_arrow_back),
                onNavigationClick = {
                    viewModel.onEvent(NoteEditorEvent.BackClicked)
                },
                onSaveClick = {
                    viewModel.onEvent(NoteEditorEvent.SaveClicked)
                }
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->

        val scrollState = rememberScrollState()
        val focusManager = LocalFocusManager.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    top = paddingValues.calculateTopPadding() + 16.dp,
                    start = 12.dp,
                    end = 12.dp,
                )
        ) {
            NoteTitleField(
                value = uiState.title,
                onValueChange = { newTitle ->
                    viewModel.onEvent(NoteEditorEvent.TitleChanged(newTitle))
                },
                errorMessage = uiState.titleError,
                keyboardActions = KeyboardActions(
                    onNext = {
                        focusManager.moveFocus(FocusDirection.Down)
                    }
                )
            )

            Spacer(Modifier.height(16.dp))

            NoteContentField(
                value = uiState.content,
                onValueChange = { newContent ->
                    viewModel.onEvent(NoteEditorEvent.ContentChanged(newContent))
                },
                onVoiceInputClick = {
                    viewModel.onEvent(NoteEditorEvent.VoiceInputStartClicked)
                }
            )

            Spacer(Modifier.height(16.dp))

            if (imageModel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
//                        .height(250.dp)
                        .requiredHeight(250.dp)
                        .border(
                            width = 0.2.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )

                    FilledIconButton(
                        onClick = {
                            viewModel.onEvent(NoteEditorEvent.ImageRemoved)
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cross),
                            contentDescription = null,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ImagePickerButton(
                        icon = painterResource(R.drawable.ic_image),
                        text = stringResource(R.string.notes_add_from_files),
                        onClick = {
                            viewModel.onEvent(NoteEditorEvent.ImageAddFromGalleryClicked)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    ImagePickerButton(
                        icon = painterResource(R.drawable.ic_camera),
                        text = stringResource(R.string.notes_add_from_camera),
                        onClick = {
                            viewModel.onEvent(NoteEditorEvent.ImageAddFromCameraClicked)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    when (val state = uiState.voiceState) {
        VoiceState.Idle -> Unit

        is VoiceState.Recording -> {
            VoiceRecordingOverlay(
                partialText = state.partialText,
                onStopClick = {
                    viewModel.onEvent(NoteEditorEvent.VoiceInputStopClicked)
                }
            )
        }

        VoiceState.Processing -> {
            VoiceProcessingOverlay(
                text = stringResource(R.string.tasks_voice_processing)
            )
        }

        is VoiceState.Success -> {
            VoiceSuccessOverlay(
                taskTitle = stringResource(
                    id = R.string.voice_recognized_text,
                    state.text
                )
            )
        }

        is VoiceState.Error -> {
            VoiceErrorOverlay(
                errorMessage = when (state.error) {
                    VoiceError.RecordingFailed -> stringResource(R.string.voice_error_recording_failed)
                    VoiceError.RecognitionFailed -> stringResource(R.string.voice_error_recognition_failed)
                    VoiceError.Network -> stringResource(R.string.voice_error_network)
                    VoiceError.Unauthorized -> stringResource(R.string.voice_error_unauthorized)
                    VoiceError.OfflineModelUnavailable -> stringResource(R.string.voice_error_offline_model)
                    VoiceError.EmptyResult -> stringResource(R.string.voice_error_empty_result)
                    VoiceError.Unknown -> stringResource(R.string.tasks_voice_unknown_error)
                },
                onRetry = { viewModel.onEvent(NoteEditorEvent.VoiceInputRetry) },
                onCancel = { viewModel.onEvent(NoteEditorEvent.VoiceInputCancel) }
            )
        }
    }
}

@Preview
@Composable
fun NoteEditorScreenPreview() {
    TaskManagerTheme {
        NoteEditorScreen(
            noteId = 1,
            onBack = { }
        )
    }
}
