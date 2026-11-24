package com.jskaleel.vizhi_tamil.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

/**
 * Accessible-mode "screen narration": when the setting is on, describes the screen in
 * a caption bar and speaks it once per visit. When TalkBack is running the spoken copy
 * is skipped (TalkBack already reads the screen and two voices would talk over each
 * other) and the caption is hidden from TalkBack to avoid a duplicate read-out.
 */
@Composable
fun ScreenNarration(message: String, modifier: Modifier = Modifier) {
    val ui = LocalVizhiUi.current
    val settings = LocalAppSettings.current
    if (!ui.isAccessible || !settings.screenNarration || message.isBlank()) return

    val context = LocalContext.current
    val speech = LocalSpeechController.current
    val locale = currentUiLocale()
    LaunchedEffect(message) {
        if (!context.isScreenReaderOn()) speech?.announce(message, locale)
    }
    NarrationBar(
        message = message,
        onReplay = { speech?.announce(message, locale) },
        modifier = modifier,
    )
}

/**
 * Compact one-line caption pill. The full sentence is spoken anyway, so only the first
 * line is shown; tapping the text expands it, and the trailing button speaks it again.
 */
@Composable
private fun NarrationBar(message: String, onReplay: () -> Unit, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable(message) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NarrationCaption(
                    message = message,
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onReplay,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(48.dp),
                ) {
                    Icon(
                        VizhiIcons.Replay,
                        contentDescription = stringResource(R.string.narration_hear_again),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * Speaker icon + caption; tap toggles one line ↔ full text. Hidden from TalkBack, which
 * already reads the screen — only the replay button is exposed.
 */
@Composable
private fun NarrationCaption(message: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .clickable(onClickLabel = stringResource(R.string.narration_show_more), onClick = onToggle)
            .clearAndSetSemantics { }
            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically,
    ) {
        Icon(
            VizhiIcons.Speaker,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Marks a composable as a polite live region so TalkBack reads changes to it. */
fun Modifier.politeLiveRegion(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
