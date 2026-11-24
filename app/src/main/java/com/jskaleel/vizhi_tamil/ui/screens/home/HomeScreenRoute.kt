package com.jskaleel.vizhi_tamil.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jskaleel.vizhi_tamil.ui.components.LocalAppSettings
import com.jskaleel.vizhi_tamil.ui.components.LocalSpeechController
import com.jskaleel.vizhi_tamil.ui.components.currentUiLocale
import com.jskaleel.vizhi_tamil.ui.components.notifyUser
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

@Composable
fun HomeScreenRoute(
    onOpenDetail: (scanId: Int, autoPlay: Boolean) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    launchCameraRequest: Boolean,
    onCameraRequestHandled: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val recent by viewModel.recentScans.collectAsStateWithLifecycle()
    val processing by viewModel.processing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val accessible = LocalVizhiUi.current.isAccessible
    val speech = LocalSpeechController.current
    val settings = LocalAppSettings.current
    val locale = currentUiLocale()

    val launchers = rememberScanLaunchers(
        onCameraPages = viewModel::onScanned,
        onPhotosPicked = viewModel::onPhotosPicked,
        onPdfPicked = viewModel::onPdfPicked,
    )

    // "New scan" from the reader comes back here and opens the camera straight away.
    LaunchedEffect(launchCameraRequest) {
        if (launchCameraRequest) {
            onCameraRequestHandled()
            launchers.camera()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                // Accessible mode starts reading the new text aloud immediately.
                is HomeEvent.OpenScan -> onOpenDetail(event.scanId, accessible)
                is HomeEvent.ShowMessage -> {
                    val message = if (event.arg != null) {
                        context.getString(event.messageRes, event.arg)
                    } else {
                        context.getString(event.messageRes)
                    }
                    context.notifyUser(message, speech, accessible && settings.screenNarration, locale)
                }
            }
        }
    }

    BackHandler(enabled = processing != null) { viewModel.onCancelProcessing() }

    if (accessible) {
        AccessibleHome(
            processing = processing,
            launchers = launchers,
            onCancelProcessing = viewModel::onCancelProcessing,
            onOpenHistory = onOpenHistory,
            onOpenSettings = onOpenSettings,
        )
    } else {
        StandardHome(
            recent = recent,
            processing = processing,
            launchers = launchers,
            onCancelProcessing = viewModel::onCancelProcessing,
            onOpenScan = { onOpenDetail(it, false) },
            onOpenHistory = onOpenHistory,
        )
    }
}
