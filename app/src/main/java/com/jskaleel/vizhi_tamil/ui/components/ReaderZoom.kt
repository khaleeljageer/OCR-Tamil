package com.jskaleel.vizhi_tamil.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.ReaderTextScale
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import kotlin.math.roundToInt

/**
 * Live reader text size. [value] follows gestures and the slider every frame; only
 * [commit] writes to settings, so a pinch or drag causes one DataStore write, not dozens.
 */
@Stable
class ReaderZoom internal constructor(initial: Float, private val persist: (Float) -> Unit) {
    var value by mutableFloatStateOf(ReaderTextScale.clamp(initial))
        private set

    fun preview(scale: Float) {
        value = ReaderTextScale.clamp(scale)
    }

    fun commit() = persist(value)

    fun set(scale: Float) {
        preview(scale)
        commit()
    }

    /** One A−/A+ step, snapped to the step grid so repeated taps land on round values. */
    fun step(direction: Int) {
        val steps = ((value - ReaderTextScale.MIN) / ReaderTextScale.STEP).roundToInt() + direction
        set(ReaderTextScale.MIN + steps * ReaderTextScale.STEP)
    }
}

@Composable
fun rememberReaderZoom(saved: Float, persist: (Float) -> Unit): ReaderZoom {
    val currentPersist by rememberUpdatedState(persist)
    val zoom = remember { ReaderZoom(saved) { currentPersist(it) } }
    // Settings load asynchronously (the first emission may be the default), so follow
    // the stored value; after our own commit it equals the live value already.
    LaunchedEffect(saved) { zoom.preview(saved) }
    return zoom
}

/**
 * Two-finger pinch changes the reader text size. Single-finger input is never consumed,
 * so scrolling and text selection keep working.
 */
fun Modifier.pinchToZoomText(zoom: ReaderZoom): Modifier = pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var zoomed = false
        do {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed >= 2) {
                val factor = event.calculateZoom()
                if (factor != 1f) {
                    zoom.preview(zoom.value * factor)
                    zoomed = true
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (zoomed) zoom.commit()
    }
}

/**
 * The "Aa" top-bar action plus the sheet it opens. [large] uses the accessible-mode
 * round button; otherwise a standard Material icon button.
 */
@Composable
fun ReaderTextSizeAction(zoom: ReaderZoom, large: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.reader_text_size_change)
    if (large) {
        RoundIconButton(VizhiIcons.TextSize, description, onClick = { open = true })
    } else {
        IconButton(onClick = { open = true }) { Icon(VizhiIcons.TextSize, description) }
    }
    if (open) ReaderTextSizeSheet(zoom = zoom, onDismiss = { open = false })
}

/** Small sheet with A− / slider / A+ and a reset; the text behind it resizes live. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderTextSizeSheet(zoom: ReaderZoom, onDismiss: () -> Unit) {
    val valueLabel = stringResource(R.string.reader_text_size_value, (zoom.value * 100).roundToInt())
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // Light scrim so the text being resized stays readable behind the sheet.
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.12f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.reader_text_size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Text(
                    valueLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            SizeSliderRow(zoom = zoom, valueLabel = valueLabel)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.reader_text_size_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { zoom.set(ReaderTextScale.DEFAULT) },
                    enabled = zoom.value != ReaderTextScale.DEFAULT,
                ) {
                    Text(stringResource(R.string.reader_text_size_reset))
                }
            }
        }
    }
}

@Composable
private fun SizeSliderRow(zoom: ReaderZoom, valueLabel: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SizeStepButton(
            glyphSize = 16,
            description = stringResource(R.string.text_size_smaller),
            enabled = zoom.value > ReaderTextScale.MIN,
            onClick = { zoom.step(-1) },
        )
        Slider(
            value = zoom.value,
            onValueChange = zoom::preview,
            onValueChangeFinished = zoom::commit,
            valueRange = ReaderTextScale.MIN..ReaderTextScale.MAX,
            steps = ((ReaderTextScale.MAX - ReaderTextScale.MIN) / ReaderTextScale.STEP).roundToInt() - 1,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .semantics { stateDescription = valueLabel },
        )
        SizeStepButton(
            glyphSize = 26,
            description = stringResource(R.string.text_size_bigger),
            enabled = zoom.value < ReaderTextScale.MAX,
            onClick = { zoom.step(+1) },
        )
    }
}

/** "A" glyph button; small A shrinks, large A grows (the familiar reader-app pattern). */
@Composable
private fun SizeStepButton(glyphSize: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(
            "A",
            fontSize = glyphSize.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
