package com.jskaleel.vizhi_tamil.ui.screens.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.AccessibleScanCard
import com.jskaleel.vizhi_tamil.ui.components.ConfirmDialog
import com.jskaleel.vizhi_tamil.ui.components.EmptyState
import com.jskaleel.vizhi_tamil.ui.components.LoadingIndicator
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.StandardScanRow
import com.jskaleel.vizhi_tamil.ui.components.snippet
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

@Composable
fun HistoryScreenRoute(
    onOpenScan: (Int) -> Unit,
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Every delete is confirmed first — an accidental tap or swipe is easy to make
    // and impossible to notice without sight.
    var pendingDelete by remember { mutableStateOf<List<ImageOCR>?>(null) }

    if (LocalVizhiUi.current.isAccessible) {
        AccessibleHistory(
            uiState = uiState,
            onOpenScan = onOpenScan,
            onBack = onBack,
            onDelete = { pendingDelete = listOf(it) },
        )
    } else {
        StandardHistory(
            uiState = uiState,
            viewModel = viewModel,
            onOpenScan = onOpenScan,
            onDelete = { pendingDelete = it },
        )
    }

    pendingDelete?.let { scans ->
        val single = scans.singleOrNull()
        ConfirmDialog(
            title = if (single != null) {
                stringResource(R.string.delete_scan_title)
            } else {
                stringResource(R.string.delete_scans_title, scans.size)
            },
            message = if (single != null) {
                stringResource(R.string.delete_scan_message, single.snippet().take(SNIPPET_LENGTH))
            } else {
                stringResource(R.string.delete_scans_message)
            },
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            destructive = true,
            onConfirm = {
                if (single != null) viewModel.onDeleteScan(single) else viewModel.onDeleteSelected()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandardHistory(
    uiState: HistoryUiState,
    viewModel: HistoryViewModel,
    onOpenScan: (Int) -> Unit,
    onDelete: (List<ImageOCR>) -> Unit,
) {
    val content = uiState as? HistoryUiState.Content
    val selectionMode = content?.inSelectionMode == true
    BackHandler(enabled = selectionMode) { viewModel.onClearSelection() }

    Scaffold(
        topBar = {
            if (selectionMode) {
                TopAppBar(
                    title = { Text(stringResource(R.string.home_selected_count, content!!.selectedIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = viewModel::onClearSelection) {
                            Icon(VizhiIcons.Close, stringResource(R.string.action_clear_selection))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                onDelete(content!!.scans.filter { it.id in content.selectedIds })
                            },
                        ) {
                            Icon(VizhiIcons.Delete, stringResource(R.string.action_delete))
                        }
                    },
                )
            } else {
                TopAppBar(title = { Text(stringResource(R.string.history_title)) })
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (uiState) {
                HistoryUiState.Loading -> LoadingIndicator()
                HistoryUiState.Empty -> EmptyState(
                    icon = VizhiIcons.History,
                    title = stringResource(R.string.history_empty_title),
                    description = stringResource(R.string.history_empty_desc),
                )
                is HistoryUiState.Content -> Column {
                    SearchField(
                        query = uiState.query,
                        onQueryChange = viewModel::onSearchChange,
                        onClear = viewModel::onClearSearch,
                    )
                    if (uiState.scans.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_no_results, uiState.query),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    } else {
                        StandardList(uiState, viewModel, onOpenScan, onDelete)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandardList(
    state: HistoryUiState.Content,
    viewModel: HistoryViewModel,
    onOpenScan: (Int) -> Unit,
    onDelete: (List<ImageOCR>) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        items(items = state.scans, key = { it.id }) { scan ->
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    // Swipe only asks; the dialog does the deleting.
                    if (value != SwipeToDismissBoxValue.Settled) onDelete(listOf(scan))
                    false
                },
            )
            SwipeToDismissBox(
                state = dismissState,
                enableDismissFromStartToEnd = false,
                enableDismissFromEndToStart = !state.inSelectionMode,
                backgroundContent = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Icon(
                            VizhiIcons.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                },
            ) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    StandardScanRow(
                        scan = scan,
                        selected = scan.id in state.selectedIds,
                        onClick = {
                            if (state.inSelectionMode) viewModel.onToggleSelection(scan.id) else onOpenScan(scan.id)
                        },
                        onLongClick = { viewModel.onToggleSelection(scan.id) },
                        onDelete = { onDelete(listOf(scan)) },
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onClear: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.home_search_hint)) },
        leadingIcon = { Icon(VizhiIcons.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(VizhiIcons.Close, contentDescription = stringResource(R.string.action_clear_search))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
    )
}

@Composable
private fun AccessibleHistory(
    uiState: HistoryUiState,
    onOpenScan: (Int) -> Unit,
    onBack: () -> Unit,
    onDelete: (ImageOCR) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.statusBarsPadding()) {
            AccessibleHeader(
                title = stringResource(R.string.history_title),
                navigation = {
                    RoundIconButton(
                        icon = VizhiIcons.Back,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBack,
                    )
                },
            )
            Box(modifier = Modifier.weight(1f)) {
                when (uiState) {
                    HistoryUiState.Loading -> LoadingIndicator()
                    HistoryUiState.Empty -> EmptyState(
                        icon = VizhiIcons.History,
                        title = stringResource(R.string.history_empty_title),
                        description = stringResource(R.string.history_empty_desc),
                    )
                    is HistoryUiState.Content -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = uiState.scans, key = { it.id }) { scan ->
                            AccessibleScanCard(
                                scan = scan,
                                onClick = { onOpenScan(scan.id) },
                                onDelete = { onDelete(scan) },
                            )
                        }
                    }
                }
            }
            val count = (uiState as? HistoryUiState.Content)?.scans?.size ?: 0
            ScreenNarration(
                if (count > 0) {
                    stringResource(R.string.narration_history, count)
                } else {
                    stringResource(R.string.narration_history_empty)
                },
            )
        }
    }
}

private const val SNIPPET_LENGTH = 60
