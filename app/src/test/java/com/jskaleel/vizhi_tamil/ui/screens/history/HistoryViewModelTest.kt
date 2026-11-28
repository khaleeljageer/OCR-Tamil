package com.jskaleel.vizhi_tamil.ui.screens.history

import com.jskaleel.vizhi_tamil.FakeOCRUseCase
import com.jskaleel.vizhi_tamil.MainDispatcherRule
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val scanA = ImageOCR("Invoice total", 90, "now", "/a.jpg", id = 1)
    private val scanB = ImageOCR("Grocery list", 70, "now", "/b.jpg", id = 2)

    @Test
    fun `empty scans produce Empty state`() = runTest {
        val useCase = FakeOCRUseCase(initialScans = emptyList())
        val viewModel = HistoryViewModel(useCase)

        collectingUiState(viewModel) {
            advanceUntilIdle()
            assertEquals(HistoryUiState.Empty, viewModel.uiState.value)
        }
    }

    @Test
    fun `search filters scans by recognised text`() = runTest {
        val useCase = FakeOCRUseCase(initialScans = listOf(scanA, scanB))
        val viewModel = HistoryViewModel(useCase)

        collectingUiState(viewModel) {
            advanceUntilIdle()
            viewModel.onSearchChange("grocery")
            advanceUntilIdle()

            val state = viewModel.uiState.value as HistoryUiState.Content
            assertEquals(listOf(scanB), state.scans)
            assertEquals("grocery", state.query)
        }
    }

    @Test
    fun `selection toggles and delete removes selected scans`() = runTest {
        val useCase = FakeOCRUseCase(initialScans = listOf(scanA, scanB))
        val viewModel = HistoryViewModel(useCase)

        collectingUiState(viewModel) {
            advanceUntilIdle()
            viewModel.onToggleSelection(scanA.id)
            advanceUntilIdle()

            assertTrue((viewModel.uiState.value as HistoryUiState.Content).inSelectionMode)

            viewModel.onDeleteSelected()
            advanceUntilIdle()

            assertEquals(listOf(listOf(scanA)), useCase.deleted)
            assertFalse((viewModel.uiState.value as HistoryUiState.Content).inSelectionMode)
        }
    }

    /** Keeps uiState (a WhileSubscribed StateFlow) active for the duration of [block]. */
    private fun kotlinx.coroutines.test.TestScope.collectingUiState(
        viewModel: HistoryViewModel,
        block: () -> Unit,
    ) {
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        block()
        job.cancel()
    }
}
