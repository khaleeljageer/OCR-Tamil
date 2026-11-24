package com.jskaleel.vizhi_tamil.data.repository

import com.googlecode.tesseract.android.TessBaseAPI
import com.jskaleel.vizhi_tamil.core.model.OCRResult
import com.jskaleel.vizhi_tamil.core.ocr.OcrConfig
import com.jskaleel.vizhi_tamil.core.ocr.TrainedDataInstaller
import com.jskaleel.vizhi_tamil.core.utils.toRelativeTimeStamp
import com.jskaleel.vizhi_tamil.data.source.local.room.dao.RecentScanDao
import com.jskaleel.vizhi_tamil.data.source.local.room.entity.RecentScan
import com.jskaleel.vizhi_tamil.data.source.local.storage.FileStorage
import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.model.ScanPageCodec
import com.jskaleel.vizhi_tamil.domain.model.buildPagedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

/** Called before each page is recognised: (1-based page number, total pages). */
typealias PageProgress = (page: Int, total: Int) -> Unit

interface OCRRepository {
    /** Recognises text across all pages, persists one scan, and returns it with its id. */
    suspend fun recognizeAndSave(
        imagePaths: List<String>,
        isPdf: Boolean = false,
        onProgress: PageProgress = { _, _ -> },
    ): OCRResult<ImageOCR>
    suspend fun getScan(id: Int): ImageOCR?
    suspend fun updateScanText(id: Int, text: String)

    /** Saves an edited PDF scan: new combined text plus re-derived page slices. */
    suspend fun updateScanPages(scan: ImageOCR)
    fun getRecentScans(): Flow<List<ImageOCR>>
    suspend fun deleteScans(scans: List<ImageOCR>)
}

class OCRRepositoryImpl @Inject constructor(
    private val tessBaseAPI: TessBaseAPI,
    private val fileStorage: FileStorage,
    private val recentScanDao: RecentScanDao,
    private val trainedDataInstaller: TrainedDataInstaller,
) : OCRRepository {

    // Tesseract init is deferred off the constructor: it must run on a background
    // thread and only after the traineddata has been copied into place.
    private val initMutex = Mutex()

    @Volatile
    private var initialized = false

    // TessBaseAPI holds native per-call state and is not thread-safe, so
    // concurrent recognition is serialised.
    private val recognitionMutex = Mutex()

    private suspend fun ensureInitialized(): Result<Unit> = initMutex.withLock {
        if (!initialized) {
            trainedDataInstaller.ensureInstalled().getOrElse {
                return@withLock Result.failure(it)
            }
            val ok = tessBaseAPI.init(fileStorage.getFilesDir().absolutePath, OcrConfig.LANGUAGE)
            if (!ok) {
                return@withLock Result.failure(IllegalStateException("Tesseract init failed"))
            }
            tessBaseAPI.pageSegMode = OcrConfig.PAGE_SEG_MODE
            initialized = true
        }
        Result.success(Unit)
    }

    override suspend fun recognizeAndSave(
        imagePaths: List<String>,
        isPdf: Boolean,
        onProgress: PageProgress,
    ): OCRResult<ImageOCR> = withContext(Dispatchers.IO) {
        if (imagePaths.isEmpty()) {
            return@withContext OCRResult.Error(OCRResult.ERROR_NO_IMAGE, "No image to scan")
        }
        ensureInitialized().getOrElse {
            return@withContext OCRResult.Error(
                OCRResult.ERROR_ENGINE,
                it.message ?: "Failed to initialise OCR engine",
            )
        }

        val recognition = recognitionMutex.withLock { recognizePages(imagePaths, onProgress) }
        if (recognition.text.isBlank()) {
            return@withContext OCRResult.Error(OCRResult.ERROR_NO_TEXT, "No text found in the image")
        }

        val timeStamp = System.currentTimeMillis()
        // PDFs keep every page image (the reader shows them page by page); other scans
        // keep the first image only, as before.
        val savedImages = if (isPdf) {
            imagePaths.map { copyImageToStorage(File(it)) }
        } else {
            listOf(copyImageToStorage(File(imagePaths.first())))
        }
        val pages = if (isPdf) {
            buildPagedText(savedImages, recognition.pageTexts).second
        } else {
            emptyList()
        }
        val id = recentScanDao.insert(
            RecentScan(
                filePath = savedImages.first(),
                timeStamp = timeStamp,
                text = recognition.text,
                accuracy = recognition.accuracy,
                isPdf = isPdf,
                pageImages = ScanPageCodec.encodeImages(pages),
                pageRanges = ScanPageCodec.encodeRanges(pages),
            ),
        ).toInt()

        OCRResult.Success(
            ImageOCR(
                id = id,
                text = recognition.text,
                accuracy = recognition.accuracy,
                timeStamp = timeStamp.toRelativeTimeStamp(),
                imagePath = savedImages.first(),
                pages = pages,
            ),
        )
    }

    private suspend fun recognizePages(
        imagePaths: List<String>,
        onProgress: PageProgress,
    ): Recognition {
        var confidenceSum = 0
        var pageCount = 0
        val pageTexts = imagePaths.mapIndexed { index, path ->
            // Cancelling (e.g. the user taps Cancel) stops between pages.
            coroutineContext.ensureActive()
            onProgress(index + 1, imagePaths.size)
            tessBaseAPI.setImage(File(path))
            val pageText = runCatching { tessBaseAPI.getUTF8Text() }.getOrDefault("").trim()
            if (pageText.isNotEmpty()) {
                confidenceSum += tessBaseAPI.meanConfidence()
                pageCount++
            }
            tessBaseAPI.clear()
            pageText
        }
        val accuracy = if (pageCount > 0) confidenceSum / pageCount else 0
        // Same joining as buildPagedText, so page slices index straight into this text.
        val text = buildPagedText(imagePaths, pageTexts).first
        return Recognition(text = text, accuracy = accuracy, pageTexts = pageTexts)
    }

    override suspend fun getScan(id: Int): ImageOCR? = withContext(Dispatchers.IO) {
        recentScanDao.getById(id)?.toImageOCR()
    }

    override suspend fun updateScanText(id: Int, text: String) = withContext(Dispatchers.IO) {
        recentScanDao.updateText(id, text)
    }

    override suspend fun updateScanPages(scan: ImageOCR) = withContext(Dispatchers.IO) {
        recentScanDao.updateTextAndPages(scan.id, scan.text, ScanPageCodec.encodeRanges(scan.pages))
    }

    override fun getRecentScans(): Flow<List<ImageOCR>> {
        return recentScanDao.getAllScan().map { scans ->
            scans.map { it.toImageOCR() }
        }
    }

    override suspend fun deleteScans(scans: List<ImageOCR>) = withContext(Dispatchers.IO) {
        scans.forEach { scan ->
            val images = (scan.pages.map { it.imagePath } + scan.imagePath).distinct()
            images.forEach { path -> runCatching { File(path).takeIf { it.exists() }?.delete() } }
        }
        recentScanDao.deleteByIds(scans.map { it.id })
    }

    private fun RecentScan.toImageOCR(): ImageOCR = ImageOCR(
        id = id,
        text = text,
        accuracy = accuracy,
        timeStamp = timeStamp.toRelativeTimeStamp(),
        imagePath = filePath,
        pages = if (isPdf) ScanPageCodec.decode(pageImages, pageRanges, text.length) else emptyList(),
    )

    private fun copyImageToStorage(tmpImagePath: File): String {
        val ocrImageDir = fileStorage.getOCRImageDir()
        val newFile = File(ocrImageDir, tmpImagePath.name)
        if (!newFile.exists()) {
            tmpImagePath.copyTo(newFile, overwrite = true)
        }
        return newFile.path
    }

    private data class Recognition(val text: String, val accuracy: Int, val pageTexts: List<String>)
}
