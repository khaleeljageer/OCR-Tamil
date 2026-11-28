package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.jskaleel.vizhi_tamil.core.export.ScanExporter
import com.jskaleel.vizhi_tamil.core.ocr.OcrConfig
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.data.repository.SettingsRepository
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.model.ReaderTextScale
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.domain.model.ScanPage
import com.jskaleel.vizhi_tamil.domain.model.withPageText
import com.jskaleel.vizhi_tamil.domain.usecase.OCRUseCase
import com.jskaleel.vizhi_tamil.ui.navigation.AppRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ImageOCRDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val ocrUseCase: OCRUseCase,
    private val settingsRepository: SettingsRepository,
    private val scanExporter: ScanExporter,
    private val speechController: SpeechController,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<AppRoute.ImageOcrDetail>()
    private val scanId = route.scanId
    private val speechKey = "scan:$scanId"

    private val _uiState = MutableStateFlow<ImageOCRDetailUiState>(ImageOCRDetailUiState.Loading)
    val uiState: StateFlow<ImageOCRDetailUiState> = _uiState.asStateFlow()

    /** Read-aloud state for this scan only (another screen's playback is ignored). */
    val playback: StateFlow<SpeechController.Playback> = speechController.playback
        .map { if (it.textKey == speechKey) it else SpeechController.Playback() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SpeechController.Playback())

    val readingSpeed: StateFlow<ReadingSpeed> = settingsRepository.settings
        .map { it.readingSpeed }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReadingSpeed.NORMAL)

    val readerTextScale: StateFlow<Float> = settingsRepository.settings
        .map { it.readerTextScale }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReaderTextScale.DEFAULT)

    private val _events = Channel<DetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.value = ImageOCRDetailUiState.Loading
        viewModelScope.launch {
            val scan = ocrUseCase.getScan(scanId)
            _uiState.value = if (scan != null) {
                ImageOCRDetailUiState.Content(scan)
            } else {
                ImageOCRDetailUiState.Error
            }
            // Auto-read once per fresh scan (accessible mode); not again after rotation.
            if (scan != null && route.autoPlay && savedStateHandle.get<Boolean>(KEY_AUTOPLAYED) != true) {
                savedStateHandle[KEY_AUTOPLAYED] = true
                play(fromOffset = 0)
            }
        }
    }

    fun onPlayPause() {
        val current = playback.value
        when {
            current.isSpeaking -> speechController.pause()
            current.position > 0 -> speechController.resume()
            else -> play(fromOffset = 0)
        }
    }

    fun onReplay() = play(fromOffset = 0)

    /**
     * Paged (PDF) play button: resumes if reading was paused on the visible page,
     * otherwise starts reading from the top of that page.
     */
    fun onPlayPausePage(page: ScanPage) {
        val current = playback.value
        when {
            current.isSpeaking -> speechController.pause()
            current.position > 0 && current.position in page.start..page.end -> speechController.resume()
            else -> play(fromOffset = page.start)
        }
    }

    fun onSpeedChange(speed: ReadingSpeed) {
        speechController.setRate(speed.rate)
        viewModelScope.launch { settingsRepository.setReadingSpeed(speed) }
    }

    fun onReaderTextScaleChange(scale: Float) {
        viewModelScope.launch { settingsRepository.setReaderTextScale(scale) }
    }

    private fun play(fromOffset: Int) {
        val scan = (_uiState.value as? ImageOCRDetailUiState.Content)?.scan ?: return
        viewModelScope.launch {
            val rate = settingsRepository.settings.first().readingSpeed.rate
            speechController.read(scan.text, rate, speechKey, fromOffset)
        }
    }

    private fun stopReading() {
        if (speechController.playback.value.textKey == speechKey) speechController.stop()
    }

    fun onStartEdit() {
        stopReading()
        updateContent { it.copy(isEditing = true, editingPage = null) }
    }

    /** PDF scans are edited one page at a time so page boundaries stay correct. */
    fun onStartEditPage(page: Int) {
        stopReading()
        updateContent { it.copy(isEditing = true, editingPage = page) }
    }

    fun onCancelEdit() = updateContent { it.copy(isEditing = false, editingPage = null) }

    fun onSaveEdit(newText: String) {
        val current = _uiState.value as? ImageOCRDetailUiState.Content ?: return
        val page = current.editingPage
        viewModelScope.launch {
            val updated = if (page != null && page in current.scan.pages.indices) {
                current.scan.withPageText(page, newText).also { ocrUseCase.updateScanPages(it) }
            } else {
                ocrUseCase.updateScanText(scanId, newText)
                current.scan.copy(text = newText)
            }
            _uiState.value = current.copy(scan = updated, isEditing = false, editingPage = null)
        }
    }

    fun onDelete() {
        val current = _uiState.value as? ImageOCRDetailUiState.Content ?: return
        stopReading()
        viewModelScope.launch {
            ocrUseCase.deleteScans(listOf(current.scan))
            _events.send(DetailEvent.Deleted)
        }
    }

    /** Saves the text as a .txt file (the fixed export format) and opens the share sheet. */
    fun onExport() {
        val current = _uiState.value as? ImageOCRDetailUiState.Content ?: return
        viewModelScope.launch {
            scanExporter.exportText(current.scan)
                .onSuccess { uri -> _events.send(DetailEvent.ShareFile(uri, OcrConfig.EXPORT_MIME_TYPE)) }
                .onFailure { _events.send(DetailEvent.ExportFailed) }
        }
    }

    override fun onCleared() {
        stopReading()
    }

    private inline fun updateContent(
        block: (ImageOCRDetailUiState.Content) -> ImageOCRDetailUiState.Content,
    ) {
        (_uiState.value as? ImageOCRDetailUiState.Content)?.let { _uiState.value = block(it) }
    }

    companion object {
        private const val KEY_AUTOPLAYED = "autoplayed"
    }
}

sealed interface ImageOCRDetailUiState {
    data object Loading : ImageOCRDetailUiState
    data class Content(
        val scan: ImageOCR,
        val isEditing: Boolean = false,
        /** Page being edited in a paged (PDF) scan; null edits the whole text. */
        val editingPage: Int? = null,
    ) : ImageOCRDetailUiState
    data object Error : ImageOCRDetailUiState
}

sealed interface DetailEvent {
    data object Deleted : DetailEvent
    data class ShareFile(val uri: Uri, val mimeType: String) : DetailEvent
    data object ExportFailed : DetailEvent
}
