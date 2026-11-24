package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.model.ScanPage
import com.jskaleel.vizhi_tamil.ui.components.ReaderScrollAnchor
import com.jskaleel.vizhi_tamil.ui.components.ReaderText
import com.jskaleel.vizhi_tamil.ui.components.ReaderZoom
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.highContrastBorder
import com.jskaleel.vizhi_tamil.ui.components.pinchToZoomText
import com.jskaleel.vizhi_tamil.ui.components.politeLiveRegion
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import kotlinx.coroutines.launch
import java.io.File

/* Pieces shared by the standard and accessible paged (PDF) result screens. */

/** Play and Edit act on the visible page; everything else is document-wide. */
internal fun DetailActions.forPage(page: ScanPage, index: Int): DetailActions = copy(
    onPlayPause = { onPlayPausePage(page) },
    onStartEdit = { onStartEditPage(index) },
)

/** Turns to the page being read whenever reading crosses into another page. */
@Composable
internal fun FollowReading(scan: ImageOCR, playback: SpeechController.Playback, pager: PagerState) {
    val readingPage = playback.highlight?.first?.let { offset ->
        scan.pages.indexOfFirst { offset in it.range }.takeIf { it >= 0 }
    }
    // Keyed on the page only, so a manual swipe sticks until reading reaches a new page.
    LaunchedEffect(readingPage) {
        if (readingPage != null && readingPage != pager.currentPage) pager.animateScrollToPage(readingPage)
    }
}

/** What one pager page shows: its image, its slice of the text, and the local highlight. */
internal data class PageModel(val index: Int, val imagePath: String, val text: String, val highlight: IntRange?) {
    companion object {
        fun of(scan: ImageOCR, index: Int, highlight: IntRange?): PageModel {
            val page = scan.pages[index]
            return PageModel(index, page.imagePath, page.textOf(scan.text), highlight?.toPageLocal(page))
        }
    }
}

/** One page: (standard) its image, then its text — or the editor when editing it. */
@Composable
internal fun PageBody(
    page: PageModel,
    zoom: ReaderZoom,
    large: Boolean,
    editor: (@Composable () -> Unit)? = null,
    footer: @Composable () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val anchor = remember(scrollState) { ReaderScrollAnchor(scrollState) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .then(anchor.contentModifier)
            .pinchToZoomText(zoom)
            .padding(horizontal = if (large) 20.dp else 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!large) PageImage(page.imagePath, page.index)
        when {
            editor != null -> editor()
            page.text.isEmpty() -> Text(
                stringResource(R.string.page_no_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
            else -> PageText(page.text, page.highlight, anchor, zoom, large)
        }
        footer()
    }
}

/** Maps the document-wide spoken range onto this page, or null if it is elsewhere. */
private fun IntRange.toPageLocal(page: ScanPage): IntRange? =
    if (first in page.range) (first - page.start)..(minOf(last, page.end - 1) - page.start) else null

@Composable
private fun PageText(text: String, highlight: IntRange?, anchor: ReaderScrollAnchor, zoom: ReaderZoom, large: Boolean) {
    val base = MaterialTheme.typography.titleLarge
    val style: TextStyle = if (large) {
        base.copy(fontSize = base.fontSize * zoom.value, lineHeight = base.lineHeight * LARGE_LINE * zoom.value)
    } else {
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = base.fontSize * zoom.value,
            lineHeight = base.lineHeight * STANDARD_LINE * zoom.value,
        )
    }
    val colors = MaterialTheme.colorScheme
    val border = if (large) highContrastBorder() else BorderStroke(1.dp, colors.outlineVariant)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (large) colors.surfaceContainer else colors.surfaceContainerLowest,
        border = border,
        modifier = Modifier.fillMaxWidth(),
    ) {
        SelectionContainer {
            ReaderText(
                text = text,
                highlight = highlight,
                anchor = anchor,
                style = style,
                modifier = Modifier.padding(20.dp),
            )
        }
    }
}

@Composable
private fun PageImage(path: String, index: Int) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current).data(File(path)).crossfade(true).build(),
        contentDescription = stringResource(R.string.page_image_description, index + 1),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    )
}

@Composable
internal fun EditField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(stringResource(R.string.detail_edit_label)) },
    )
}

/** ‹ "Page 3 of 12" › — the label is a live region so TalkBack announces page turns. */
@Composable
internal fun PageNavBar(pager: PagerState, large: Boolean) {
    val scope = rememberCoroutineScope()
    val current = pager.currentPage
    val last = pager.pageCount - 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (large) 16.dp else 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavButton(VizhiIcons.ChevronLeft, stringResource(R.string.page_previous), current > 0, large) {
            scope.launch { pager.animateScrollToPage(current - 1) }
        }
        Text(
            stringResource(R.string.page_indicator, current + 1, pager.pageCount),
            style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .politeLiveRegion(),
        )
        NavButton(VizhiIcons.ChevronRight, stringResource(R.string.page_next), current < last, large) {
            scope.launch { pager.animateScrollToPage(current + 1) }
        }
    }
}

@Composable
private fun NavButton(icon: ImageVector, description: String, enabled: Boolean, large: Boolean, onClick: () -> Unit) {
    when {
        // Keep the slot so the label doesn't shift when an end is reached.
        large && !enabled -> Box(Modifier.size(56.dp))
        large -> RoundIconButton(icon, description, onClick, outlined = true)
        else -> IconButton(onClick = onClick, enabled = enabled) { Icon(icon, description) }
    }
}

private const val STANDARD_LINE = 1.2f
private const val LARGE_LINE = 1.25f
