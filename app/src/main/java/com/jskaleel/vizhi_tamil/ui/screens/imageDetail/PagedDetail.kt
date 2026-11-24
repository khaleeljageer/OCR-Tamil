package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.ConfidenceBadge
import com.jskaleel.vizhi_tamil.ui.components.ReaderTextSizeAction
import com.jskaleel.vizhi_tamil.ui.components.ReaderZoom
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SecondaryButton
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons

/*
 * PDF results: one swipeable page per PDF page (its image above its text) instead of
 * one image over the whole document. Read-aloud still runs over the combined text;
 * the pager follows the page being read, and Play starts from the visible page.
 */

// ---------------------------------------------------------------- Standard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagedStandardDetail(
    content: ImageOCRDetailUiState.Content,
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    zoom: ReaderZoom,
    actions: DetailActions,
) {
    val scan = content.scan
    val pager = rememberPagerState { scan.pages.size }
    FollowReading(scan, playback, pager)
    val pageActions = actions.forPage(scan.pages[pager.currentPage], pager.currentPage)
    var editText by rememberSaveable(scan.id, content.editingPage) {
        mutableStateOf(content.editingPage?.let { scan.pages[it].textOf(scan.text) }.orEmpty())
    }

    Scaffold(
        topBar = {
            PagedTopBar(
                isEditing = content.isEditing,
                actions = actions,
                pageActions = pageActions,
                onSave = { actions.onSave(editText) },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            FloatingPlayerHost(
                playback = playback,
                speed = speed,
                actions = pageActions,
                showPlayer = !content.isEditing,
            ) { bottomInset ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomInset),
                ) {
                    ScanMetaRow(scan = scan, zoom = zoom.takeUnless { content.isEditing })
                    HorizontalPager(
                        state = pager,
                        userScrollEnabled = !content.isEditing,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.weight(1f),
                    ) { index ->
                        PageBody(
                            page = PageModel.of(scan, index, playback.highlight),
                            zoom = zoom,
                            large = false,
                            editor = if (content.isEditing && content.editingPage == index) {
                                { EditField(editText) { editText = it } }
                            } else {
                                null
                            },
                        )
                    }
                    if (scan.pages.size > 1) PageNavBar(pager = pager, large = false)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Accessible

@Composable
fun PagedAccessibleDetail(
    content: ImageOCRDetailUiState.Content,
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    zoom: ReaderZoom,
    actions: DetailActions,
) {
    val scan = content.scan
    val pager = rememberPagerState { scan.pages.size }
    FollowReading(scan, playback, pager)
    val pageActions = actions.forPage(scan.pages[pager.currentPage], pager.currentPage)

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            AccessibleHeader(
                title = stringResource(R.string.detail_title),
                navigation = { RoundIconButton(VizhiIcons.Back, stringResource(R.string.action_back), actions.onBack) },
                actions = {
                    ReaderTextSizeAction(zoom = zoom, large = true)
                    RoundIconButton(VizhiIcons.Share, stringResource(R.string.action_share), actions.onShareText)
                },
            )
            // Explicit buttons (not only swiping): swipes are awkward with TalkBack.
            if (scan.pages.size > 1) PageNavBar(pager = pager, large = true)
            HorizontalPager(state = pager, beyondViewportPageCount = 1, modifier = Modifier.weight(1f)) { index ->
                PageBody(page = PageModel.of(scan, index, playback.highlight), zoom = zoom, large = true) {
                    SecondaryButton(stringResource(R.string.action_copy_text), actions.onCopy, icon = VizhiIcons.Copy)
                    SecondaryButton(stringResource(R.string.action_save_txt), actions.onExport, icon = VizhiIcons.Save)
                    SecondaryButton(
                        stringResource(R.string.action_delete_scan),
                        actions.onDelete,
                        icon = VizhiIcons.Delete,
                    )
                }
            }
            AccessiblePlayer(playback = playback, speed = speed, actions = pageActions)
            ScreenNarration(stringResource(R.string.narration_result))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PagedTopBar(
    isEditing: Boolean,
    actions: DetailActions,
    pageActions: DetailActions,
    onSave: () -> Unit,
) {
    TopAppBar(
        title = { Text(stringResource(R.string.detail_title)) },
        navigationIcon = {
            IconButton(onClick = actions.onBack) { Icon(VizhiIcons.Back, stringResource(R.string.action_back)) }
        },
        actions = {
            if (isEditing) {
                IconButton(onClick = onSave) { Icon(VizhiIcons.Check, stringResource(R.string.action_save)) }
                IconButton(onClick = actions.onCancelEdit) {
                    Icon(VizhiIcons.Close, stringResource(R.string.action_cancel))
                }
            } else {
                IconButton(onClick = actions.onCopy) { Icon(VizhiIcons.Copy, stringResource(R.string.action_copy)) }
                IconButton(onClick = actions.onShareText) {
                    Icon(VizhiIcons.Share, stringResource(R.string.action_share))
                }
                OverflowMenu(pageActions)
            }
        },
    )
}

/** Accuracy · time, with the text-size action at the end ([zoom] null hides it). */
@Composable
private fun ScanMetaRow(scan: ImageOCR, zoom: ReaderZoom?) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConfidenceBadge(accuracy = scan.accuracy)
        Spacer(Modifier.width(8.dp))
        Text(
            text = scan.timeStamp,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (zoom != null) ReaderTextSizeAction(zoom = zoom, large = false)
    }
}
