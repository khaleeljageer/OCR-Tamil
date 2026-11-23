package com.jskaleel.vizhi_tamil.ui.screens.home

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.jskaleel.vizhi_tamil.R

/** The three ways to bring text into the app: camera, gallery photos, or a PDF. */
@Stable
class ScanLaunchers internal constructor(
    val camera: () -> Unit,
    val gallery: () -> Unit,
    val pdf: () -> Unit,
)

@Composable
fun rememberScanLaunchers(
    onCameraPages: (List<String>) -> Unit,
    onPhotosPicked: (List<Uri>) -> Unit,
    onPdfPicked: (Uri) -> Unit,
): ScanLaunchers {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val cameraCallback by rememberUpdatedState(onCameraPages)
    val photosCallback by rememberUpdatedState(onPhotosPicked)
    val pdfCallback by rememberUpdatedState(onPdfPicked)

    val scannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                ?.pages
                ?.mapNotNull { it.imageUri.path }
                .orEmpty()
            cameraCallback(pages)
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS),
    ) { uris -> if (uris.isNotEmpty()) photosCallback(uris) }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) pdfCallback(uri) }

    return remember(activity, scannerLauncher, photoLauncher, pdfLauncher) {
        ScanLaunchers(
            camera = { startDocumentScan(activity, context) { scannerLauncher.launch(it) } },
            gallery = {
                photoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            pdf = { pdfLauncher.launch(arrayOf(PDF_MIME)) },
        )
    }
}

private fun startDocumentScan(
    activity: Activity?,
    context: Context,
    launch: (IntentSenderRequest) -> Unit,
) {
    if (activity == null) return
    // ML Kit's scanner gives edge detection, auto-capture and its own gallery import.
    val options = GmsDocumentScannerOptions.Builder()
        .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
        .setGalleryImportAllowed(true)
        .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
        .build()

    GmsDocumentScanning.getClient(options)
        .getStartScanIntent(activity)
        .addOnSuccessListener { sender -> launch(IntentSenderRequest.Builder(sender).build()) }
        .addOnFailureListener {
            Toast.makeText(context, context.getString(R.string.error_camera_unavailable), Toast.LENGTH_LONG).show()
        }
}

private const val MAX_PHOTOS = 10
private const val PDF_MIME = "application/pdf"
