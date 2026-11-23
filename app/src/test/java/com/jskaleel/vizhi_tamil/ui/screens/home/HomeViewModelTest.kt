package com.jskaleel.vizhi_tamil.ui.screens.home

import com.jskaleel.vizhi_tamil.FakeImageImporter
import com.jskaleel.vizhi_tamil.FakeOCRUseCase
import com.jskaleel.vizhi_tamil.MainDispatcherRule
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.core.model.OCRResult
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val scanA = ImageOCR("Invoice total", 90, "now", "/a.jpg", id = 1)

    @Test
    fun `onScanned emits OpenScan with the new id`() = runTest {
        val useCase = FakeOCRUseCase(initialScans = listOf(scanA))
        val viewModel = HomeViewModel(useCase, FakeImageImporter())

        val received = collectEvents(viewModel) {
            viewModel.onScanned(listOf("/tmp/page.jpg"))
            advanceUntilIdle()
        }

        assertEquals(HomeEvent.OpenScan(42), received.first())
        assertEquals(listOf("/tmp/page.jpg"), useCase.lastRecognizedPaths)
        assertNull(viewModel.processing.value)
    }

    @Test
    fun `picked photos are imported then recognised`() = runTest {
        val useCase = FakeOCRUseCase()
        val viewModel = HomeViewModel(useCase, FakeImageImporter(photoPaths = listOf("/tmp/p1.jpg", "/tmp/p2.jpg")))

        val received = collectEvents(viewModel) {
            viewModel.onPhotosPicked(emptyList())
            advanceUntilIdle()
        }

        assertEquals(listOf("/tmp/p1.jpg", "/tmp/p2.jpg"), useCase.lastRecognizedPaths)
        assertEquals(HomeEvent.OpenScan(42), received.first())
    }

    @Test
    fun `no text found maps to a friendly message`() = runTest {
        val useCase = FakeOCRUseCase().apply {
            recognizeResult = OCRResult.Error(OCRResult.ERROR_NO_TEXT, "No text")
        }
        val viewModel = HomeViewModel(useCase, FakeImageImporter())

        val received = collectEvents(viewModel) {
            viewModel.onScanned(listOf("/tmp/page.jpg"))
            advanceUntilIdle()
        }

        assertEquals(HomeEvent.ShowMessage(R.string.error_no_text), received.first())
    }

    @Test
    fun `photos that cannot be decoded report an open-file error without running OCR`() = runTest {
        val useCase = FakeOCRUseCase()
        val viewModel = HomeViewModel(useCase, FakeImageImporter(photoPaths = emptyList()))

        val received = collectEvents(viewModel) {
            viewModel.onPhotosPicked(emptyList())
            advanceUntilIdle()
        }

        assertEquals(HomeEvent.ShowMessage(R.string.error_open_file), received.first())
        assertNull(useCase.lastRecognizedPaths)
    }

    private fun TestScope.collectEvents(viewModel: HomeViewModel, block: () -> Unit): List<HomeEvent> {
        val received = mutableListOf<HomeEvent>()
        val job = backgroundScope.launch { viewModel.events.collect { received += it } }
        block()
        job.cancel()
        return received
    }
}
