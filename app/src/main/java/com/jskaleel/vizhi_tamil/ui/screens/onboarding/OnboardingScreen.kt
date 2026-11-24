package com.jskaleel.vizhi_tamil.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import com.jskaleel.vizhi_tamil.ui.components.AppLanguage
import com.jskaleel.vizhi_tamil.ui.components.PrimaryButton
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SecondaryButton
import com.jskaleel.vizhi_tamil.ui.components.applyAppLanguage
import com.jskaleel.vizhi_tamil.ui.components.currentAppLanguage
import com.jskaleel.vizhi_tamil.ui.components.currentUiLocale
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.screens.settings.audience
import com.jskaleel.vizhi_tamil.ui.screens.settings.effects
import com.jskaleel.vizhi_tamil.ui.screens.settings.title

/**
 * First-run flow, always rendered in the large accessible style (we don't yet know
 * who is holding the phone). When it finishes the app is fully usable offline.
 */
@Composable
fun OnboardingRoute(
    viewModel: OnboardingViewModel = hiltViewModel(),
    setupViewModel: VoiceSetupViewModel = hiltViewModel(),
) {
    val step by viewModel.step.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val setupState by setupViewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = step != OnboardingStep.WELCOME) { viewModel.back() }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            StepHeader(step = step, onBack = viewModel::back)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        onSpeak = viewModel::speak,
                        onContinue = viewModel::next,
                    )
                    OnboardingStep.CHOOSE_MODE -> ChooseModeStep(
                        selected = selectedMode,
                        screenReaderOn = viewModel.screenReaderOn,
                        onSelect = viewModel::selectMode,
                        onContinue = viewModel::next,
                    )
                    OnboardingStep.SETUP -> SetupStep(
                        state = setupState,
                        setupViewModel = setupViewModel,
                        onFinish = viewModel::finish,
                    )
                }
            }
            ScreenNarration(
                stringResource(
                    when (step) {
                        OnboardingStep.WELCOME -> R.string.narration_onboarding_welcome
                        OnboardingStep.CHOOSE_MODE -> R.string.narration_onboarding_mode
                        OnboardingStep.SETUP -> R.string.narration_onboarding_setup
                    },
                ),
            )
        }
    }
}

@Composable
private fun StepHeader(step: OnboardingStep, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step != OnboardingStep.WELCOME) {
            RoundIconButton(VizhiIcons.Back, stringResource(R.string.action_back), onBack)
        } else {
            Spacer(Modifier.width(56.dp))
        }
        Text(
            stringResource(R.string.onboarding_step, step.ordinal + 1, OnboardingStep.entries.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun WelcomeStep(
    onSpeak: (String, java.util.Locale) -> Unit,
    onContinue: () -> Unit,
) {
    var showWalkthrough by rememberSaveable { mutableStateOf(false) }
    val walkthrough = stringResource(R.string.walkthrough_intro)
    val locale = currentUiLocale()

    Box(
        modifier = Modifier
            .size(80.dp)
            .padding(top = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(VizhiIcons.Eye, contentDescription = null, modifier = Modifier.size(44.dp))
            }
        }
    }
    Text(
        stringResource(R.string.onboarding_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onboarding_body), style = MaterialTheme.typography.bodyLarge)

    Text(
        stringResource(R.string.onboarding_choose_language),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    val current = currentAppLanguage()
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppLanguage.entries.forEach { language ->
            LanguageCard(
                language = language,
                selected = language == current,
                onClick = { applyAppLanguage(language) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    SecondaryButton(
        text = stringResource(R.string.onboarding_hear),
        icon = VizhiIcons.Speaker,
        onClick = {
            showWalkthrough = true
            onSpeak(walkthrough, locale)
        },
    )
    if (showWalkthrough) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(walkthrough, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
        }
    }
    PrimaryButton(text = stringResource(R.string.action_continue), onClick = onContinue)
}

@Composable
private fun LanguageCard(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 104.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = MaterialTheme.shapes.large,
        color = selectedContainer(selected),
        contentColor = selectedContent(selected),
        border = if (selected) {
            BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        },
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                if (language == AppLanguage.TAMIL) "அ" else "A",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(language.nativeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ChooseModeStep(
    selected: UiMode?,
    screenReaderOn: Boolean,
    onSelect: (UiMode) -> Unit,
    onContinue: () -> Unit,
) {
    Text(
        stringResource(R.string.onboarding_mode_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onboarding_mode_body), style = MaterialTheme.typography.bodyLarge)
    if (screenReaderOn) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Text(
                stringResource(R.string.onboarding_mode_talkback),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Accessible first: it is the safer default for the app's primary users.
        ModeCard(UiMode.ACCESSIBLE, selected == UiMode.ACCESSIBLE) { onSelect(UiMode.ACCESSIBLE) }
        ModeCard(UiMode.STANDARD, selected == UiMode.STANDARD) { onSelect(UiMode.STANDARD) }
    }
    PrimaryButton(
        text = stringResource(R.string.action_continue),
        onClick = onContinue,
        enabled = selected != null,
    )
    if (selected == null) {
        Text(
            stringResource(R.string.onboarding_mode_pick_one),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModeCard(mode: UiMode, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = MaterialTheme.shapes.large,
        color = selectedContainer(selected),
        contentColor = selectedContent(selected),
        border = if (selected) {
            BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        },
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected, onClick = null)
                Spacer(Modifier.width(8.dp))
                Text(mode.title(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(mode.audience(), style = MaterialTheme.typography.bodyLarge)
            mode.effects().forEach { effect ->
                Text("•  $effect", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SetupStep(
    state: VoiceSetupUiState,
    setupViewModel: VoiceSetupViewModel,
    onFinish: () -> Unit,
) {
    val tamilSample = stringResource(R.string.voice_sample_tamil)
    val englishSample = stringResource(R.string.voice_sample_english)
    Text(
        stringResource(R.string.onboarding_setup_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onboarding_setup_body), style = MaterialTheme.typography.bodyLarge)
    VoiceSetupContent(
        state = state,
        onRefresh = setupViewModel::refresh,
        onRetryOcr = setupViewModel::retryOcr,
        onTestVoice = { setupViewModel.testVoice(tamilSample, englishSample) },
    )
    if (state.isComplete) {
        PrimaryButton(
            text = stringResource(R.string.onboarding_finish),
            icon = VizhiIcons.Check,
            onClick = onFinish,
        )
    } else {
        Text(
            stringResource(R.string.onboarding_setup_incomplete),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecondaryButton(
            text = stringResource(R.string.onboarding_finish_later),
            onClick = onFinish,
            enabled = state.ocrReady,
        )
    }
}

@Composable
private fun selectedContainer(selected: Boolean) =
    if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer

@Composable
private fun selectedContent(selected: Boolean) =
    if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
