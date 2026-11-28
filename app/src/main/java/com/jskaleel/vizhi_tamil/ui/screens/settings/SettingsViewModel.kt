package com.jskaleel.vizhi_tamil.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.data.repository.SettingsRepository
import com.jskaleel.vizhi_tamil.domain.model.AppSettings
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.domain.model.TextSize
import com.jskaleel.vizhi_tamil.domain.model.ThemeMode
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val speechController: SpeechController,
) : ViewModel() {

    val uiState: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings(onboardingCompleted = true),
        )

    fun onUiModeChange(mode: UiMode) = update { settingsRepository.setUiMode(mode) }

    fun onThemeChange(mode: ThemeMode) = update { settingsRepository.setThemeMode(mode) }

    fun onTextSizeChange(size: TextSize) = update { settingsRepository.setTextSize(size) }

    /** Steps text size up (+1) or down (-1), clamped to the available sizes. */
    fun onTextSizeStep(delta: Int) = update {
        val sizes = TextSize.entries
        val current = settingsRepository.settings.first().textSize
        settingsRepository.setTextSize(sizes[(current.ordinal + delta).coerceIn(0, sizes.lastIndex)])
    }

    fun onReadingSpeedChange(speed: ReadingSpeed) {
        speechController.setRate(speed.rate)
        update { settingsRepository.setReadingSpeed(speed) }
    }

    fun onScreenNarrationChange(enabled: Boolean) =
        update { settingsRepository.setScreenNarration(enabled) }

    fun onHighContrastChange(enabled: Boolean) =
        update { settingsRepository.setHighContrast(enabled) }

    private inline fun update(crossinline block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
