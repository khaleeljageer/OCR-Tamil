package com.jskaleel.vizhi_tamil.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jskaleel.vizhi_tamil.core.ocr.TrainedDataInstaller
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

data class VoiceSetupUiState(
    val checking: Boolean = true,
    val voice: SpeechController.VoiceStatus = SpeechController.VoiceStatus(),
    val ocrReady: Boolean = false,
    val ocrFailed: Boolean = false,
) {
    /** OCR + 4 voice steps. */
    val doneCount: Int
        get() = listOf(
            ocrReady,
            voice.googleTtsInstalled,
            voice.tamilVoiceInstalled,
            voice.englishVoiceInstalled,
            voice.googleTtsIsDefault,
        ).count { it }

    val totalCount: Int get() = STEP_COUNT
    val isComplete: Boolean get() = doneCount == STEP_COUNT

    private companion object {
        const val STEP_COUNT = 5
    }
}

/**
 * Drives the "get ready" checklist: copies the bundled OCR models and checks Google
 * Speech Services + offline Tamil/English voices. Re-checked every time the screen
 * resumes, because each fix happens in another app (Play Store, Google TTS, Settings).
 */
@HiltViewModel
class VoiceSetupViewModel @Inject constructor(
    private val speechController: SpeechController,
    private val trainedDataInstaller: TrainedDataInstaller,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoiceSetupUiState())
    val uiState: StateFlow<VoiceSetupUiState> = _uiState.asStateFlow()

    init {
        prepareOcr()
        refresh()
    }

    private fun prepareOcr() {
        viewModelScope.launch {
            val ok = trainedDataInstaller.isInstalled() || trainedDataInstaller.ensureInstalled().isSuccess
            _uiState.update { it.copy(ocrReady = ok, ocrFailed = !ok) }
        }
    }

    fun retryOcr() {
        _uiState.update { it.copy(ocrFailed = false) }
        prepareOcr()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(checking = true) }
            val status = withTimeoutOrNull(CHECK_TIMEOUT_MILLIS) { speechController.voiceStatus() }
            _uiState.update { it.copy(checking = false, voice = status ?: it.voice) }
        }
    }

    fun testVoice(tamilSample: String, englishSample: String) {
        speechController.speakSample(tamilSample, englishSample)
    }

    companion object {
        private const val CHECK_TIMEOUT_MILLIS = 8_000L
    }
}
