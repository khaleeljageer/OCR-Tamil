package com.jskaleel.vizhi_tamil.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.tts.VoiceSetupIntents
import com.jskaleel.vizhi_tamil.ui.components.PrimaryButton
import com.jskaleel.vizhi_tamil.ui.components.SecondaryButton
import com.jskaleel.vizhi_tamil.ui.components.highContrastBorder
import com.jskaleel.vizhi_tamil.ui.components.politeLiveRegion
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons

/**
 * The setup checklist. Every step that needs another app has a button that opens
 * exactly the right screen, and the list re-checks itself when the user returns.
 */
@Composable
fun VoiceSetupContent(
    state: VoiceSetupUiState,
    onRefresh: () -> Unit,
    onRetryOcr: () -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }
    val voice = state.voice

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.politeLiveRegion()) {
            Text(
                stringResource(R.string.setup_progress, state.doneCount, state.totalCount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.size(6.dp))
            LinearProgressIndicator(
                progress = { state.doneCount / state.totalCount.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SetupStep(
            title = stringResource(R.string.setup_ocr_title),
            done = state.ocrReady,
            busy = !state.ocrReady && !state.ocrFailed,
            status = stringResource(
                when {
                    state.ocrReady -> R.string.setup_ocr_ready
                    state.ocrFailed -> R.string.setup_ocr_failed
                    else -> R.string.setup_ocr_preparing
                },
            ),
            actionLabel = if (state.ocrFailed) stringResource(R.string.action_retry) else null,
            onAction = onRetryOcr,
        )
        SetupStep(
            title = stringResource(R.string.setup_google_title),
            done = voice.googleTtsInstalled,
            busy = state.checking && !voice.googleTtsInstalled,
            status = stringResource(
                if (voice.googleTtsInstalled) R.string.setup_google_done else R.string.setup_google_todo,
            ),
            actionLabel = stringResource(R.string.setup_google_action),
            onAction = { VoiceSetupIntents.installGoogleTts(context) },
        )
        SetupStep(
            title = stringResource(R.string.setup_tamil_title),
            done = voice.tamilVoiceInstalled,
            busy = state.checking && !voice.tamilVoiceInstalled,
            status = stringResource(
                if (voice.tamilVoiceInstalled) R.string.setup_voice_done else R.string.setup_tamil_todo,
            ),
            actionLabel = stringResource(R.string.setup_tamil_action),
            actionEnabled = voice.googleTtsInstalled,
            onAction = { VoiceSetupIntents.installVoiceData(context) },
        )
        SetupStep(
            title = stringResource(R.string.setup_english_title),
            done = voice.englishVoiceInstalled,
            busy = state.checking && !voice.englishVoiceInstalled,
            status = stringResource(
                if (voice.englishVoiceInstalled) R.string.setup_voice_done else R.string.setup_english_todo,
            ),
            actionLabel = stringResource(R.string.setup_english_action),
            actionEnabled = voice.googleTtsInstalled,
            onAction = { VoiceSetupIntents.installVoiceData(context) },
        )
        SetupStep(
            title = stringResource(R.string.setup_default_title),
            done = voice.googleTtsIsDefault,
            busy = state.checking && !voice.googleTtsIsDefault,
            status = stringResource(
                if (voice.googleTtsIsDefault) R.string.setup_default_done else R.string.setup_default_todo,
            ),
            actionLabel = stringResource(R.string.setup_default_action),
            actionEnabled = voice.googleTtsInstalled,
            onAction = { VoiceSetupIntents.openTtsSettings(context) },
        )

        SecondaryButton(
            text = stringResource(R.string.setup_test_voice),
            icon = VizhiIcons.Speaker,
            onClick = onTestVoice,
            enabled = voice.engineReady,
        )
    }
}

@Composable
private fun SetupStep(
    title: String,
    done: Boolean,
    busy: Boolean,
    status: String,
    actionLabel: String?,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = highContrastBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                StatusDisc(done = done, busy = busy)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!done && actionLabel != null) {
                Spacer(Modifier.size(12.dp))
                PrimaryButton(text = actionLabel, onClick = onAction, enabled = actionEnabled)
            }
        }
    }
}

@Composable
private fun StatusDisc(done: Boolean, busy: Boolean) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        when {
            done -> Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(VizhiIcons.Check, contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
            busy -> CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 4.dp)
            else -> Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(40.dp),
            ) {}
        }
    }
}
