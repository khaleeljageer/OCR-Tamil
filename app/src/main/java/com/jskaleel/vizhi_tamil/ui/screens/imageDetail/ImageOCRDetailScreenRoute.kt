package com.jskaleel.vizhi_tamil.ui.screens.imageDetail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.ScanPage
import com.jskaleel.vizhi_tamil.ui.components.ConfirmDialog
import com.jskaleel.vizhi_tamil.ui.components.ErrorState
import com.jskaleel.vizhi_tamil.ui.components.LoadingIndicator
import com.jskaleel.vizhi_tamil.ui.components.LocalAppSettings
import com.jskaleel.vizhi_tamil.ui.components.LocalSpeechController
import com.jskaleel.vizhi_tamil.ui.components.currentUiLocale
import com.jskaleel.vizhi_tamil.ui.components.notifyUser
import com.jskaleel.vizhi_tamil.ui.components.rememberReaderZoom
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

/** Event handlers for both detail layouts. */
data class DetailActions(
    val onBack: () -> Unit,
    val onNewScan: () -> Unit,
    val onPlayPause: () -> Unit,
    val onReplay: () -> Unit,
    val onSpeedChange: (com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed) -> Unit,
    val onCopy: () -> Unit,
    val onShareText: () -> Unit,
    val onExport: () -> Unit,
    val onStartEdit: () -> Unit,
    val onStartEditPage: (Int) -> Unit,
    val onPlayPausePage: (ScanPage) -> Unit,
    val onCancelEdit: () -> Unit,
    val onSave: (String) -> Unit,
    val onDelete: () -> Unit,
)

@Composable
fun ImageOCRDetailScreenRoute(
    onBack: () -> Unit,
    onNewScan: () -> Unit,
    viewModel: ImageOCRDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val speed by viewModel.readingSpeed.collectAsStateWithLifecycle()
    val readerScale by viewModel.readerTextScale.collectAsStateWithLifecycle()
    val zoom = rememberReaderZoom(readerScale, viewModel::onReaderTextScaleChange)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val accessible = LocalVizhiUi.current.isAccessible
    val speech = LocalSpeechController.current
    val narrate = accessible && LocalAppSettings.current.screenNarration
    val locale = currentUiLocale()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                DetailEvent.Deleted -> onBack()
                is DetailEvent.ShareFile -> context.shareFile(event.uri, event.mimeType)
                DetailEvent.ExportFailed -> context.notifyUser(
                    context.getString(R.string.detail_export_failed), speech, narrate, locale,
                )
            }
        }
    }

    when (val state = uiState) {
        ImageOCRDetailUiState.Loading -> LoadingIndicator()

        ImageOCRDetailUiState.Error -> ErrorState(
            title = stringResource(R.string.error_title),
            message = stringResource(R.string.detail_not_found),
            retryLabel = stringResource(R.string.action_retry),
            onRetry = viewModel::retry,
        )

        is ImageOCRDetailUiState.Content -> {
            val text = state.scan.text
            val actions = DetailActions(
                onBack = onBack,
                onNewScan = onNewScan,
                onPlayPause = viewModel::onPlayPause,
                onReplay = viewModel::onReplay,
                onSpeedChange = viewModel::onSpeedChange,
                onCopy = {
                    clipboard.setText(AnnotatedString(text))
                    context.notifyUser(context.getString(R.string.detail_copied), speech, narrate, locale)
                },
                onShareText = { context.shareText(text) },
                onExport = viewModel::onExport,
                onStartEdit = viewModel::onStartEdit,
                onStartEditPage = viewModel::onStartEditPage,
                onPlayPausePage = viewModel::onPlayPausePage,
                onCancelEdit = viewModel::onCancelEdit,
                onSave = viewModel::onSaveEdit,
                onDelete = { confirmDelete = true },
            )
            when {
                state.scan.isPaged && accessible -> PagedAccessibleDetail(state, playback, speed, zoom, actions)
                state.scan.isPaged -> PagedStandardDetail(state, playback, speed, zoom, actions)
                accessible -> AccessibleDetail(state, playback, speed, zoom, actions)
                else -> StandardDetail(state, playback, speed, zoom, actions)
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_scan_title),
            message = stringResource(R.string.delete_scan_message_open),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                viewModel.onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

private fun Context.shareFile(uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, getString(R.string.action_save_txt)))
}

private fun Context.shareText(text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(intent, getString(R.string.action_share)))
}
