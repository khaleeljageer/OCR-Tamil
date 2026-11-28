package com.jskaleel.vizhi_tamil.core.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.jskaleel.vizhi_tamil.core.ocr.OcrConfig
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Writes a scan's recognised text to a .txt file and returns a shareable content Uri. */
@Singleton
class ScanExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun exportText(scan: ImageOCR): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
                val file = File(dir, "vizhi_scan_${scan.id}.${OcrConfig.EXPORT_EXTENSION}")
                file.writeText(scan.text)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }

    companion object {
        private const val EXPORT_DIR = "exports"
    }
}
