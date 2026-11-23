package com.jskaleel.vizhi_tamil.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.R

/** Where a scan is in the pipeline; drives the processing screen's step list. */
data class ProcessingState(
    val stage: Stage = Stage.PREPARING,
    val page: Int = 0,
    val totalPages: Int = 0,
) {
    enum class Stage { PREPARING, RECOGNIZING }
}

/** Full-screen "reading your text" state with step list and Cancel. */
@Composable
fun ProcessingContent(
    state: ProcessingState,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recognizing = state.stage == ProcessingState.Stage.RECOGNIZING
    val pageText = if (recognizing && state.totalPages > 1) {
        stringResource(R.string.processing_page, state.page, state.totalPages)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(96.dp),
            strokeWidth = 8.dp,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Column(
            modifier = Modifier.politeLiveRegion(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.processing_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pageText ?: stringResource(R.string.processing_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Step(stringResource(R.string.processing_step_received), done = recognizing, current = !recognizing)
            Step(stringResource(R.string.processing_step_reading), done = false, current = recognizing)
            Step(stringResource(R.string.processing_step_ready), done = false, current = false)
        }
        SecondaryButton(
            text = stringResource(R.string.action_cancel),
            onClick = onCancel,
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

@Composable
private fun Step(text: String, done: Boolean, current: Boolean) {
    val marker = when {
        done -> "✓"
        current -> "●"
        else -> "○"
    }
    val spoken = stringResource(
        when {
            done -> R.string.processing_step_state_done
            current -> R.string.processing_step_state_current
            else -> R.string.processing_step_state_pending
        },
        text,
    )
    Text(
        text = "$marker  $text",
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
        color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
