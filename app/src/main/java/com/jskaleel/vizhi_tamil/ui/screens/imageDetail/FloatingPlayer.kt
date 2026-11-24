package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.screens.settings.label
import kotlin.math.roundToInt

/**
 * Standard-mode reader layout: [content] fills the screen and the read-aloud player
 * floats over its bottom edge — collapsed to a mini player (play/pause + progress) or
 * expanded to the full sheet. [content] receives the player's current height so it can
 * pad its end and never hide text behind it. [showPlayer] false (e.g. while editing)
 * removes the player.
 */
@Composable
fun FloatingPlayerHost(
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    actions: DetailActions,
    showPlayer: Boolean,
    content: @Composable BoxScope.(bottomInset: Dp) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var playerHeight by remember { mutableIntStateOf(0) }
    val inset = with(LocalDensity.current) { if (showPlayer) playerHeight.toDp() else 0.dp }
    Box(modifier = Modifier.fillMaxSize()) {
        content(inset)
        if (showPlayer) {
            AnimatedContent(
                targetState = expanded,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { it / 2 } + fadeOut())
                },
                contentAlignment = Alignment.BottomCenter,
                label = "player",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { playerHeight = it.height },
            ) { isExpanded ->
                if (isExpanded) {
                    PlayerSheet(
                        playback = playback,
                        speed = speed,
                        actions = actions,
                        modifier = Modifier.verticalSwipe(onSwipeDown = { expanded = false }),
                        header = { CollapseHeader(onCollapse = { expanded = false }) },
                    )
                } else {
                    MiniPlayer(playback, speed, actions.onPlayPause, onExpand = { expanded = true })
                }
            }
        }
    }
}

/** Collapsed player: play/pause inside a progress ring, status text, and expand. */
@Composable
private fun MiniPlayer(
    playback: SpeechController.Playback,
    speed: ReadingSpeed,
    onPlayPause: () -> Unit,
    onExpand: () -> Unit,
) {
    val expandLabel = stringResource(R.string.player_expand)
    val percent = (playback.progress * PERCENT).roundToInt().coerceIn(0, PERCENT)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(40.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 8.dp,
            modifier = Modifier.verticalSwipe(onSwipeUp = onExpand),
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { playback.progress },
                        modifier = Modifier.size(64.dp),
                        strokeWidth = 3.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    PlayButton(playback.isSpeaking, onPlayPause, size = 52)
                }
                Column(
                    modifier = Modifier
                        .clickable(onClickLabel = expandLabel, onClick = onExpand)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        stringResource(R.string.player_progress, percent),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        stringResource(R.string.player_speed, speed.label()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onExpand) { Icon(VizhiIcons.ChevronUp, expandLabel) }
            }
        }
    }
}

/** Grab handle + collapse button shown at the top of the expanded sheet. */
@Composable
private fun CollapseHeader(onCollapse: () -> Unit) {
    val label = stringResource(R.string.player_collapse)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(48.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(width = 36.dp, height = 4.dp),
            ) {}
        }
        IconButton(onClick = onCollapse) { Icon(VizhiIcons.ChevronDown, label) }
    }
}

/** Calls [onSwipeUp]/[onSwipeDown] once a vertical drag passes a small threshold. */
private fun Modifier.verticalSwipe(onSwipeUp: () -> Unit = {}, onSwipeDown: () -> Unit = {}): Modifier =
    pointerInput(Unit) {
        val threshold = SWIPE_THRESHOLD.dp.toPx()
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                when {
                    total < -threshold -> onSwipeUp()
                    total > threshold -> onSwipeDown()
                }
            },
        ) { change, dragAmount ->
            change.consume()
            total += dragAmount
        }
    }

private const val PERCENT = 100
private const val SWIPE_THRESHOLD = 24
