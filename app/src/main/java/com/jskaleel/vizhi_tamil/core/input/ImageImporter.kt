package com.jskaleel.vizhi_tamil.core.input

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/** Converts picked photos / PDFs into local image files for OCR. */
interface ImageImporter {
    suspend fun importImages(uris: List<Uri>): List<String>

    /** Renders up to [MAX_PDF_PAGES] pages. Throws [IOException] for unreadable/protected PDFs. */
    suspend fun renderPdf(uri: Uri): PdfPages

    data class PdfPages(val paths: List<String>, val totalPages: Int) {
        val truncated: Boolean get() = totalPages > paths.size
    }

    companion object {
        const val MAX_PDF_PAGES = 20
    }
}

/**
 * Turns gallery photos and PDF documents into local JPEG files that Tesseract can
 * read. Photos are EXIF-rotated and downsampled; PDF pages are rendered at ~300 dpi
 * on a white background (transparent pages would otherwise OCR as black).
 */
@Singleton
class ImageImporterImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageImporter {

    override suspend fun importImages(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        val dir = freshDir()
        uris.mapIndexedNotNull { index, uri ->
            coroutineContext.ensureActive()
            runCatching { decodeImage(uri) }.getOrNull()?.let { bitmap ->
                File(dir, "photo_${System.currentTimeMillis()}_$index.jpg").also { file ->
                    bitmap.writeJpeg(file)
                    bitmap.recycle()
                }.absolutePath
            }
        }
    }

    override suspend fun renderPdf(uri: Uri): ImageImporter.PdfPages = withContext(Dispatchers.IO) {
        val dir = freshDir()
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Cannot open PDF")
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                // Names must be unique: the first page is kept as the scan's thumbnail.
                val stamp = System.currentTimeMillis()
                val count = minOf(total, ImageImporter.MAX_PDF_PAGES)
                val paths = (0 until count).map { index ->
                    coroutineContext.ensureActive()
                    renderer.openPage(index).use { page ->
                        val scale = minOf(
                            PDF_DPI / POINTS_PER_INCH,
                            MAX_DIMENSION.toFloat() / maxOf(page.width, page.height),
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        val matrix = Matrix().apply { setScale(scale, scale) }
                        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        File(dir, "pdf_${stamp}_page_${index + 1}.jpg").also { file ->
                            bitmap.writeJpeg(file)
                            bitmap.recycle()
                        }.absolutePath
                    }
                }
                ImageImporter.PdfPages(paths = paths, totalPages = total)
            }
        }
    }

    private fun decodeImage(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIMENSION) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val rotation = resolver.openInputStream(uri)?.use { stream ->
            when (
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (rotation == 0f) return decoded
        val rotated = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height,
            Matrix().apply { postRotate(rotation) }, true,
        )
        if (rotated != decoded) decoded.recycle()
        return rotated
    }

    private fun Bitmap.writeJpeg(file: File) {
        file.outputStream().use { compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
    }

    /** Each import gets its own folder; older imports are cleared to bound cache size. */
    private fun freshDir(): File {
        val root = File(context.cacheDir, IMPORT_DIR)
        root.deleteRecursively()
        return File(root, System.currentTimeMillis().toString()).apply { mkdirs() }
    }

    companion object {
        private const val IMPORT_DIR = "imports"
        private const val MAX_DIMENSION = 3_000
        private const val PDF_DPI = 300f
        private const val POINTS_PER_INCH = 72f
        private const val JPEG_QUALITY = 95
    }
}
