package com.jskaleel.vizhi_tamil.ui.screens.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

/** Settings → Voice setup: the same checklist as onboarding, available any time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSetupScreenRoute(
    onBack: () -> Unit,
    viewModel: VoiceSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tamilSample = stringResource(R.string.voice_sample_tamil)
    val englishSample = stringResource(R.string.voice_sample_english)
    val body: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                stringResource(R.string.voice_setup_body),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            VoiceSetupContent(
                state = state,
                onRefresh = viewModel::refresh,
                onRetryOcr = viewModel::retryOcr,
                onTestVoice = { viewModel.testVoice(tamilSample, englishSample) },
            )
        }
    }

    if (LocalVizhiUi.current.isAccessible) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.statusBarsPadding()) {
                AccessibleHeader(
                    title = stringResource(R.string.voice_setup_title),
                    navigation = {
                        RoundIconButton(VizhiIcons.Back, stringResource(R.string.action_back), onBack)
                    },
                )
                body(
                    Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                )
                ScreenNarration(stringResource(R.string.narration_onboarding_setup))
            }
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.voice_setup_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(VizhiIcons.Back, stringResource(R.string.action_back))
                        }
                    },
                )
            },
        ) { padding -> body(Modifier.padding(padding)) }
    }
}
