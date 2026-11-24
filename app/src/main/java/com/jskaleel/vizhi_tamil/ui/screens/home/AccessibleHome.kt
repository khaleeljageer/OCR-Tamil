package com.jskaleel.vizhi_tamil.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.TextSize
import com.jskaleel.vizhi_tamil.ui.components.AppLanguage
import com.jskaleel.vizhi_tamil.ui.components.BigActionCard
import com.jskaleel.vizhi_tamil.ui.components.ProcessingContent
import com.jskaleel.vizhi_tamil.ui.components.ProcessingState
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SegmentedChoice
import com.jskaleel.vizhi_tamil.ui.components.applyAppLanguage
import com.jskaleel.vizhi_tamil.ui.components.currentAppLanguage
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.screens.settings.SettingsViewModel

/**
 * Accessibility-first home: three very large actions, quick language and text-size
 * controls, header buttons for History and Settings, and a spoken screen description.
 */
@Composable
fun AccessibleHome(
    processing: ProcessingState?,
    launchers: ScanLaunchers,
    onCancelProcessing: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            if (processing != null) {
                ProcessingContent(
                    state = processing,
                    onCancel = onCancelProcessing,
                    modifier = Modifier.weight(1f),
                )
                ScreenNarration(stringResource(R.string.narration_processing))
            } else {
                HomeActions(settingsViewModel, settings.textSize, launchers, onOpenHistory, onOpenSettings)
                ScreenNarration(stringResource(R.string.narration_home))
            }
        }
    }
}

@Composable
private fun ColumnScope.HomeActions(
    settingsViewModel: SettingsViewModel,
    textSize: TextSize,
    launchers: ScanLaunchers,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RoundIconButton(
                icon = VizhiIcons.History,
                contentDescription = stringResource(R.string.history_title),
                onClick = onOpenHistory,
            )
            RoundIconButton(
                icon = VizhiIcons.Settings,
                contentDescription = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
            )
        }

        // Quick controls: language + text size, as in the accessible mock-up.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SegmentedChoice(
                options = AppLanguage.entries,
                selected = currentAppLanguage(),
                label = { it.nativeName },
                onSelect = ::applyAppLanguage,
                modifier = Modifier.weight(1f),
            )
            RoundIconButton(
                icon = VizhiIcons.Minus,
                contentDescription = stringResource(R.string.text_size_smaller),
                onClick = { settingsViewModel.onTextSizeStep(-1) },
                outlined = true,
                size = 52.dp,
            )
            RoundIconButton(
                icon = VizhiIcons.Plus,
                contentDescription = stringResource(R.string.text_size_bigger),
                onClick = { settingsViewModel.onTextSizeStep(+1) },
                outlined = true,
                size = 52.dp,
            )
        }
        if (textSize == TextSize.LARGEST || textSize == TextSize.SMALL) {
            Text(
                text = stringResource(
                    if (textSize == TextSize.LARGEST) {
                        R.string.text_size_at_max
                    } else {
                        R.string.text_size_at_min
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = stringResource(R.string.home_greeting),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() },
        )
        BigActionCard(
            icon = VizhiIcons.Camera,
            title = stringResource(R.string.source_camera),
            description = stringResource(R.string.source_camera_desc),
            onClick = launchers.camera,
            iconContainer = MaterialTheme.colorScheme.primaryContainer,
            iconContent = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        BigActionCard(
            icon = VizhiIcons.Gallery,
            title = stringResource(R.string.source_gallery_long),
            description = stringResource(R.string.source_gallery_desc),
            onClick = launchers.gallery,
            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
            iconContent = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        BigActionCard(
            icon = VizhiIcons.Pdf,
            title = stringResource(R.string.source_pdf_long),
            description = stringResource(R.string.source_pdf_desc),
            onClick = launchers.pdf,
            iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
            iconContent = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}
