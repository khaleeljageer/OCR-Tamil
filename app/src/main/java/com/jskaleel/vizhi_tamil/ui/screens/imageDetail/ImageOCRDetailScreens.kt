package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.ConfidenceBadge
import com.jskaleel.vizhi_tamil.ui.components.ReaderScrollAnchor
import com.jskaleel.vizhi_tamil.ui.components.ReaderText
import com.jskaleel.vizhi_tamil.ui.components.ReaderTextSizeAction
import com.jskaleel.vizhi_tamil.ui.components.ReaderZoom
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SecondaryButton
import com.jskaleel.vizhi_tamil.ui.components.SegmentedChoice
import com.jskaleel.vizhi_tamil.ui.components.highContrastBorder
import com.jskaleel.vizhi_tamil.ui.components.pinchToZoomText
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.screens.settings.label
import java.io.File

// ---------------------------------------------------------------- Standard (Material)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandardDetail(
    content: ImageOCRDetailUiState.Content,
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    zoom: ReaderZoom,
    actions: DetailActions,
) {
    val scan = content.scan
    var editText by rememberSaveable(scan.id, content.isEditing) { mutableStateOf(scan.text) }
    val scrollState = rememberScrollState()
    val anchor = remember(scrollState) { ReaderScrollAnchor(scrollState) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(VizhiIcons.Back, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (content.isEditing) {
                        IconButton(onClick = { actions.onSave(editText) }) {
                            Icon(VizhiIcons.Check, stringResource(R.string.action_save))
                        }
                        IconButton(onClick = actions.onCancelEdit) {
                            Icon(VizhiIcons.Close, stringResource(R.string.action_cancel))
                        }
                    } else {
                        IconButton(onClick = actions.onCopy) {
                            Icon(VizhiIcons.Copy, stringResource(R.string.action_copy))
                        }
                        IconButton(onClick = actions.onShareText) {
                            Icon(VizhiIcons.Share, stringResource(R.string.action_share))
                        }
                        OverflowMenu(actions)
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            FloatingPlayerHost(
                playback = playback,
                speed = speed,
                actions = actions,
                showPlayer = !content.isEditing,
            ) { bottomInset ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .then(anchor.contentModifier)
                        .pinchToZoomText(zoom)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ScanImage(imagePath = scan.imagePath)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ConfidenceBadge(accuracy = scan.accuracy)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = scan.timeStamp,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        // Text size sits with the text it changes; hidden while editing (the edit
                        // field is not scaled).
                        if (!content.isEditing) ReaderTextSizeAction(zoom = zoom, large = false)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (content.isEditing) {
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyLarge,
                            label = { Text(stringResource(R.string.detail_edit_label)) },
                        )
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                ReaderText(
                                    text = scan.text,
                                    highlight = playback.highlight,
                                    anchor = anchor,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = MaterialTheme.typography.titleLarge.fontSize * zoom.value,
                                        lineHeight = MaterialTheme.typography.titleLarge.lineHeight * 1.2f * zoom.value,
                                    ),
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp + bottomInset))
                }
            }
        }
    }
}

@Composable
internal fun OverflowMenu(actions: DetailActions) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(VizhiIcons.More, stringResource(R.string.action_more))
    }
    fun closeThen(action: () -> Unit): () -> Unit = {
        expanded = false
        action()
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        MenuItem(VizhiIcons.Save, R.string.action_save_txt, closeThen(actions.onExport))
        MenuItem(VizhiIcons.Edit, R.string.action_edit, closeThen(actions.onStartEdit))
        MenuItem(VizhiIcons.Delete, R.string.action_delete, closeThen(actions.onDelete))
    }
}

@Composable
private fun MenuItem(icon: ImageVector, labelRes: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(labelRes), style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun ScanImage(imagePath: String) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context).data(File(imagePath)).crossfade(true).build(),
        contentDescription = stringResource(R.string.detail_image_description),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(PREVIEW_RATIO)
            .clip(RoundedCornerShape(16.dp)),
    )
}

/** Bottom "player" sheet from the Material mock-up: progress, transport, speed chips. */
@Composable
internal fun PlayerSheet(
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    actions: DetailActions,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            header()
            ProgressLine(playback = playback, speed = speed)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LabeledSideButton(VizhiIcons.Replay, stringResource(R.string.action_from_start), actions.onReplay)
                PlayButton(playback.isSpeaking, actions.onPlayPause, size = 80)
                LabeledSideButton(VizhiIcons.Camera, stringResource(R.string.action_new_scan), actions.onNewScan)
            }
            Spacer(Modifier.height(12.dp))
            SegmentedChoice(
                options = ReadingSpeed.entries,
                selected = speed,
                label = { it.label() },
                onSelect = actions.onSpeedChange,
            )
        }
    }
}

@Composable
private fun ProgressLine(playback: SpeechController.Playback, speed: ReadingSpeed) {
    val percent = (playback.progress * PERCENT).toInt().coerceIn(0, PERCENT)
    LinearProgressIndicator(
        progress = { playback.progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.player_progress, percent),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.player_speed, speed.label()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LabeledSideButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.widthIn(min = 88.dp),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Big play/pause control. Its label always says what tapping will do. */
@Composable
internal fun PlayButton(isSpeaking: Boolean, onClick: () -> Unit, size: Int) {
    val label = stringResource(if (isSpeaking) R.string.action_pause else R.string.action_play)
    val state = stringResource(if (isSpeaking) R.string.player_state_reading else R.string.player_state_stopped)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(size.dp)
            .semantics {
                contentDescription = label
                stateDescription = state
            },
        shape = RoundedCornerShape((size * 0.32f).dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 3.dp,
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                if (isSpeaking) VizhiIcons.Pause else VizhiIcons.Play,
                contentDescription = null,
                modifier = Modifier.size((size * 0.45f).dp),
            )
        }
    }
}

// ---------------------------------------------------------------- Accessible

@Composable
fun AccessibleDetail(
    content: ImageOCRDetailUiState.Content,
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    zoom: ReaderZoom,
    actions: DetailActions,
) {
    val scan = content.scan
    val scrollState = rememberScrollState()
    val anchor = remember(scrollState) { ReaderScrollAnchor(scrollState) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            AccessibleHeader(
                title = stringResource(R.string.detail_title),
                navigation = {
                    RoundIconButton(VizhiIcons.Back, stringResource(R.string.action_back), actions.onBack)
                },
                actions = {
                    ReaderTextSizeAction(zoom = zoom, large = true)
                    RoundIconButton(VizhiIcons.Share, stringResource(R.string.action_share), actions.onShareText)
                },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .then(anchor.contentModifier)
                    .pinchToZoomText(zoom)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = highContrastBorder(),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ReaderText(
                        text = scan.text,
                        highlight = playback.highlight,
                        anchor = anchor,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = MaterialTheme.typography.titleLarge.fontSize * zoom.value,
                            lineHeight = MaterialTheme.typography.titleLarge.lineHeight * 1.25f * zoom.value,
                        ),
                        modifier = Modifier.padding(20.dp),
                    )
                }
                Text(
                    stringResource(R.string.detail_more_actions),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                SecondaryButton(stringResource(R.string.action_copy_text), actions.onCopy, icon = VizhiIcons.Copy)
                SecondaryButton(stringResource(R.string.action_save_txt), actions.onExport, icon = VizhiIcons.Save)
                SecondaryButton(stringResource(R.string.action_delete_scan), actions.onDelete, icon = VizhiIcons.Delete)
            }
            AccessiblePlayer(playback = playback, speed = speed, actions = actions)
            // Constant text: the narration is spoken once on arrival, not on every play/pause.
            ScreenNarration(stringResource(R.string.narration_result))
        }
    }
}

@Composable
internal fun AccessiblePlayer(
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    actions: DetailActions,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = highContrastBorder(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LabeledRound(VizhiIcons.Replay, stringResource(R.string.action_from_start), actions.onReplay)
                PlayButton(playback.isSpeaking, actions.onPlayPause, size = 96)
                LabeledRound(VizhiIcons.Camera, stringResource(R.string.action_new_scan), actions.onNewScan)
            }
            Text(
                stringResource(R.string.settings_reading_speed),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics { },
            )
            SegmentedChoice(
                options = ReadingSpeed.entries,
                selected = speed,
                label = { it.label() },
                onSelect = actions.onSpeedChange,
                minHeight = 56.dp,
            )
        }
    }
}

@Composable
private fun LabeledRound(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.widthIn(min = 96.dp),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(56.dp),
            ) {
                Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private const val PREVIEW_RATIO = 4f / 3f
private const val PERCENT = 100
