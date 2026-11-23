package com.jskaleel.vizhi_tamil.ui.screens.onboarding

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.data.repository.SettingsRepository
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import com.jskaleel.vizhi_tamil.ui.components.isScreenReaderOn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingStep { WELCOME, CHOOSE_MODE, SETUP }

/**
 * Onboarding: language → choose the experience → get everything ready (OCR models,
 * Google TTS and voices). State lives in SavedStateHandle so a language switch
 * (which recreates the activity) or process death keeps the user's place.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val settingsRepository: SettingsRepository,
    private val speechController: SpeechController,
    @ApplicationContext context: Context,
) : ViewModel() {

    /** TalkBack users almost certainly want the accessible experience; pre-select it. */
    val screenReaderOn: Boolean = context.isScreenReaderOn()

    val step: StateFlow<OnboardingStep> =
        savedStateHandle.getStateFlow(KEY_STEP, OnboardingStep.WELCOME)

    val selectedMode: StateFlow<UiMode?> = savedStateHandle.getStateFlow(
        KEY_MODE,
        if (screenReaderOn) UiMode.ACCESSIBLE else null,
    )

    init {
        speechController.initialize()
    }

    fun next() {
        val steps = OnboardingStep.entries
        savedStateHandle[KEY_STEP] = steps[(step.value.ordinal + 1).coerceAtMost(steps.lastIndex)]
    }

    fun back() {
        val steps = OnboardingStep.entries
        savedStateHandle[KEY_STEP] = steps[(step.value.ordinal - 1).coerceAtLeast(0)]
    }

    fun selectMode(mode: UiMode) {
        savedStateHandle[KEY_MODE] = mode
    }

    fun speak(text: String, locale: java.util.Locale) {
        speechController.announce(text, locale)
    }

    fun finish() {
        val mode = selectedMode.value ?: UiMode.STANDARD
        speechController.stop()
        viewModelScope.launch {
            settingsRepository.setUiMode(mode)
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    private companion object {
        const val KEY_STEP = "step"
        const val KEY_MODE = "mode"
    }
}
