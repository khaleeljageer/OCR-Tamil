package com.jskaleel.vizhi_tamil.ui.screens.home

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.input.ImageImporter
import com.jskaleel.vizhi_tamil.core.model.OCRResult
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.usecase.OCRUseCase
import com.jskaleel.vizhi_tamil.ui.components.ProcessingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val ocrUseCase: OCRUseCase,
    private val imageImporter: ImageImporter,
) : ViewModel() {

    /** Latest few scans for the Standard home screen; null until the first DB emission. */
    val recentScans: StateFlow<List<ImageOCR>?> = ocrUseCase.getRecentScans()
        .map { it.take(RECENT_COUNT) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    private val _processing = MutableStateFlow<ProcessingState?>(null)
    val processing: StateFlow<ProcessingState?> = _processing.asStateFlow()

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var job: Job? = null

    /** Pages captured by the ML Kit document scanner (already local JPEG files). */
    fun onScanned(imagePaths: List<String>) {
        if (imagePaths.isEmpty()) return
        process { imagePaths }
    }

    fun onPhotosPicked(uris: List<Uri>) = process { imageImporter.importImages(uris) }

    fun onPdfPicked(uri: Uri) = process(isPdf = true) {
        val pages = imageImporter.renderPdf(uri)
        if (pages.truncated) {
            _events.send(HomeEvent.ShowMessage(R.string.pdf_truncated, ImageImporter.MAX_PDF_PAGES))
        }
        pages.paths
    }

    fun onCancelProcessing() {
        job?.cancel()
        job = null
        _processing.value = null
    }

    private fun process(isPdf: Boolean = false, source: suspend () -> List<String>) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _processing.value = ProcessingState()
            val paths = try {
                source()
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
            if (paths.isNullOrEmpty()) {
                _processing.value = null
                _events.send(HomeEvent.ShowMessage(R.string.error_open_file))
                return@launch
            }
            val result = ocrUseCase.recognizeAndSave(paths, isPdf) { page, total ->
                _processing.value = ProcessingState(ProcessingState.Stage.RECOGNIZING, page, total)
            }
            _processing.value = null
            _events.send(
                when (result) {
                    is OCRResult.Success -> HomeEvent.OpenScan(result.data.id)
                    is OCRResult.Error -> HomeEvent.ShowMessage(result.code.toMessage())
                },
            )
        }
    }

    @StringRes
    private fun Int?.toMessage(): Int = when (this) {
        OCRResult.ERROR_NO_TEXT -> R.string.error_no_text
        OCRResult.ERROR_NO_IMAGE -> R.string.error_open_file
        else -> R.string.error_engine
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val RECENT_COUNT = 3
    }
}

sealed interface HomeEvent {
    data class OpenScan(val scanId: Int) : HomeEvent
    data class ShowMessage(@StringRes val messageRes: Int, val arg: Int? = null) : HomeEvent
}
