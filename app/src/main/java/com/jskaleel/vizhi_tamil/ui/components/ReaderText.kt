package com.jskaleel.vizhi_tamil.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

/**
 * Holds the scroll container's *content* coordinates so [ReaderText] can scroll the
 * word being read into view. Attach [contentModifier] after `verticalScroll(...)`.
 */
class ReaderScrollAnchor(val scrollState: ScrollState) {
    internal var content: LayoutCoordinates? = null
    val contentModifier: Modifier = Modifier.onGloballyPositioned { content = it }
}

/**
 * Recognised text with the word (or sentence) currently being spoken highlighted;
 * text already read is dimmed slightly. While reading, the highlighted line is kept
 * in the upper third of the viewport.
 */
@Composable
fun ReaderText(
    text: String,
    highlight: IntRange?,
    anchor: ReaderScrollAnchor?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val ui = LocalVizhiUi.current
    val readColor = MaterialTheme.colorScheme.onSurfaceVariant
    val safeHighlight = highlight?.takeIf { it.first >= 0 && it.last < text.length && !it.isEmpty() }
    val annotated = remember(text, safeHighlight, ui, readColor) {
        buildAnnotatedString {
            append(text)
            if (safeHighlight != null) {
                addStyle(SpanStyle(color = readColor), 0, safeHighlight.first)
                addStyle(
                    SpanStyle(
                        background = ui.highlight,
                        color = ui.onHighlight,
                        fontWeight = FontWeight.Bold,
                    ),
                    safeHighlight.first,
                    safeHighlight.last + 1,
                )
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(safeHighlight?.first, layout) {
        val start = safeHighlight?.first ?: return@LaunchedEffect
        val textLayout = layout ?: return@LaunchedEffect
        val scrollAnchor = anchor ?: return@LaunchedEffect
        val content = scrollAnchor.content ?: return@LaunchedEffect
        val textCoords = coordinates?.takeIf { it.isAttached } ?: return@LaunchedEffect
        if (!content.isAttached) return@LaunchedEffect
        val textTop = content.localPositionOf(textCoords, Offset.Zero).y
        val lineTop = textLayout.getLineTop(textLayout.getLineForOffset(start))
        val scroll = scrollAnchor.scrollState
        val viewport = scroll.viewportSize
        val target = (textTop + lineTop - viewport / 3f).toInt().coerceIn(0, scroll.maxValue)
        val visibleTop = scroll.value
        val lineY = (textTop + lineTop).toInt()
        // Only move when the line has left the comfortable reading band.
        if (lineY < visibleTop + viewport / 6 || lineY > visibleTop + viewport * 2 / 3) {
            scroll.animateScrollTo(target)
        }
    }

    Text(
        text = annotated,
        style = style,
        color = MaterialTheme.colorScheme.onSurface,
        onTextLayout = { layout = it },
        modifier = modifier.onGloballyPositioned { coordinates = it },
    )
}
