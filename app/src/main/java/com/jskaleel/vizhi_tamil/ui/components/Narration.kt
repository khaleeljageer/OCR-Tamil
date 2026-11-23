package com.jskaleel.vizhi_tamil.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
    NarrationBar(message = message, modifier = modifier)
}

@Composable
private fun NarrationBar(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        androidx.compose.foundation.layout.Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(VizhiIcons.Speaker, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Marks a composable as a polite live region so TalkBack reads changes to it. */
fun Modifier.politeLiveRegion(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
