package com.jskaleel.vizhi_tamil.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.AppSettings
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.domain.model.TextSize
import com.jskaleel.vizhi_tamil.domain.model.ThemeMode
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.AppLanguage
import com.jskaleel.vizhi_tamil.ui.components.LocalSpeechController
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SecondaryButton
import com.jskaleel.vizhi_tamil.ui.components.SegmentedChoice
import com.jskaleel.vizhi_tamil.ui.components.SettingsCard
import com.jskaleel.vizhi_tamil.ui.components.SwitchRow
import com.jskaleel.vizhi_tamil.ui.components.applyAppLanguage
import com.jskaleel.vizhi_tamil.ui.components.currentAppLanguage
import com.jskaleel.vizhi_tamil.ui.components.currentUiLocale
import com.jskaleel.vizhi_tamil.ui.components.isScreenReaderOn
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

@Composable
fun SettingsScreenRoute(
    onBack: () -> Unit,
    onOpenVoiceSetup: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = SettingsActions(
        onUiModeChange = viewModel::onUiModeChange,
        onThemeChange = viewModel::onThemeChange,
        onTextSizeStep = viewModel::onTextSizeStep,
        onReadingSpeedChange = viewModel::onReadingSpeedChange,
        onScreenNarrationChange = viewModel::onScreenNarrationChange,
        onHighContrastChange = viewModel::onHighContrastChange,
        onOpenVoiceSetup = onOpenVoiceSetup,
        onOpenAbout = onOpenAbout,
    )
    if (LocalVizhiUi.current.isAccessible) {
        AccessibleSettings(settings = settings, actions = actions, onBack = onBack)
    } else {
        StandardSettings(settings = settings, actions = actions)
    }
}

data class SettingsActions(
    val onUiModeChange: (UiMode) -> Unit,
    val onThemeChange: (ThemeMode) -> Unit,
    val onTextSizeStep: (Int) -> Unit,
    val onReadingSpeedChange: (ReadingSpeed) -> Unit,
    val onScreenNarrationChange: (Boolean) -> Unit,
    val onHighContrastChange: (Boolean) -> Unit,
    val onOpenVoiceSetup: () -> Unit,
    val onOpenAbout: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandardSettings(settings: AppSettings, actions: SettingsActions) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ViewModeCard(current = settings.uiMode, onChange = actions.onUiModeChange)
            LanguageCard()
            ChoiceCard(
                title = stringResource(R.string.settings_theme),
                options = ThemeMode.entries,
                selected = settings.themeMode,
                label = { it.label() },
                onSelect = actions.onThemeChange,
            )
            ChoiceCard(
                title = stringResource(R.string.settings_reading_speed),
                options = ReadingSpeed.entries,
                selected = settings.readingSpeed,
                label = { it.label() },
                onSelect = actions.onReadingSpeedChange,
            )
            LinksCard(actions)
            FixedOcrCard()
        }
    }
}

@Composable
private fun AccessibleSettings(settings: AppSettings, actions: SettingsActions, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            AccessibleHeader(
                title = stringResource(R.string.settings_title),
                navigation = {
                    RoundIconButton(
                        icon = VizhiIcons.Back,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBack,
                    )
                },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ViewModeCard(current = settings.uiMode, onChange = actions.onUiModeChange)
                LanguageCard()
                TextSizeCard(size = settings.textSize, onStep = actions.onTextSizeStep)
                ChoiceCard(
                    title = stringResource(R.string.settings_reading_speed),
                    options = ReadingSpeed.entries,
                    selected = settings.readingSpeed,
                    label = { it.label() },
                    onSelect = actions.onReadingSpeedChange,
                )
                SettingsCard(contentPadding = 4.dp) {
                    SwitchRow(
                        title = stringResource(R.string.settings_narration),
                        description = stringResource(R.string.settings_narration_desc),
                        checked = settings.screenNarration,
                        onCheckedChange = actions.onScreenNarrationChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.settings_high_contrast),
                        description = stringResource(R.string.settings_high_contrast_desc),
                        checked = settings.highContrast,
                        onCheckedChange = actions.onHighContrastChange,
                    )
                }
                ChoiceCard(
                    title = stringResource(R.string.settings_theme),
                    options = ThemeMode.entries,
                    selected = settings.themeMode,
                    label = { it.label() },
                    onSelect = actions.onThemeChange,
                )
                LinksCard(actions)
                FixedOcrCard()
            }
            ScreenNarration(stringResource(R.string.narration_settings))
        }
    }
}

/**
 * Shows the active experience and explains, before anything changes, exactly what
 * switching to the other one will do.
 */
@Composable
private fun ViewModeCard(current: UiMode, onChange: (UiMode) -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val other = if (current == UiMode.STANDARD) UiMode.ACCESSIBLE else UiMode.STANDARD
    val context = LocalContext.current
    val speech = LocalSpeechController.current
    val locale = currentUiLocale()
    val switchedMessage = stringResource(R.string.mode_switched, other.title())

    SettingsCard(title = stringResource(R.string.settings_view_mode)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(R.string.settings_view_mode_current, current.title()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                current.audience(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = stringResource(R.string.mode_switch_to, other.title()),
                icon = VizhiIcons.Swap,
                onClick = { confirming = true },
            )
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            icon = { Icon(VizhiIcons.Swap, contentDescription = null) },
            title = { Text(stringResource(R.string.mode_switch_confirm_title, other.title())) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(other.audience(), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.mode_switch_what_changes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    other.effects().forEach { effect ->
                        Text("•  $effect", style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        stringResource(R.string.mode_switch_reversible),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onChange(other)
                        if (!context.isScreenReaderOn()) speech?.announce(switchedMessage, locale)
                    },
                ) { Text(stringResource(R.string.mode_switch_confirm, other.title())) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun LanguageCard() {
    ChoiceCard(
        title = stringResource(R.string.settings_language),
        options = AppLanguage.entries,
        selected = currentAppLanguage(),
        label = { it.nativeName },
        onSelect = ::applyAppLanguage,
    )
}

@Composable
private fun <T> ChoiceCard(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    SettingsCard(title = title) {
        SegmentedChoice(
            options = options,
            selected = selected,
            label = label,
            onSelect = onSelect,
            modifier = Modifier.padding(horizontal = 20.dp),
            minHeight = if (LocalVizhiUi.current.isAccessible) 56.dp else 48.dp,
        )
    }
}

@Composable
private fun TextSizeCard(size: TextSize, onStep: (Int) -> Unit) {
    val stepDescription = stringResource(
        R.string.text_size_state,
        size.label(),
        size.ordinal + 1,
        TextSize.entries.size,
    )
    SettingsCard(title = stringResource(R.string.settings_text_size)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = VizhiIcons.Minus,
                    contentDescription = stringResource(R.string.text_size_smaller),
                    onClick = { onStep(-1) },
                    outlined = true,
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clearAndSetSemantics { contentDescription = stepDescription },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextSize.entries.forEach { step ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (step.ordinal <= size.ordinal) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                ),
                        )
                    }
                }
                RoundIconButton(
                    icon = VizhiIcons.Plus,
                    contentDescription = stringResource(R.string.text_size_bigger),
                    onClick = { onStep(+1) },
                    outlined = true,
                )
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(R.string.text_size_preview),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun LinksCard(actions: SettingsActions) {
    SettingsCard(contentPadding = 4.dp) {
        LinkRow(
            icon = VizhiIcons.Speaker,
            title = stringResource(R.string.voice_setup_title),
            description = stringResource(R.string.voice_setup_row_desc),
            onClick = actions.onOpenVoiceSetup,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LinkRow(
            icon = VizhiIcons.Info,
            title = stringResource(R.string.about_title),
            description = stringResource(R.string.about_row_desc),
            onClick = actions.onOpenAbout,
        )
    }
}

@Composable
fun LinkRow(
    icon: ImageVector,
    title: String,
    description: String?,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .semantics { role = Role.Button }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (description != null) {
                    Text(
                        description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                VizhiIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** OCR options are fixed now; this card just states them so nobody wonders. */
@Composable
private fun FixedOcrCard() {
    SettingsCard(title = stringResource(R.string.settings_ocr_title)) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FixedRow(
                stringResource(R.string.settings_language_ocr),
                stringResource(R.string.settings_ocr_language_value),
            )
            FixedRow(stringResource(R.string.settings_psm), stringResource(R.string.settings_psm_value))
            FixedRow(stringResource(R.string.settings_export), stringResource(R.string.settings_export_value))
            Text(
                stringResource(R.string.settings_ocr_offline_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FixedRow(label: String, value: String) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
