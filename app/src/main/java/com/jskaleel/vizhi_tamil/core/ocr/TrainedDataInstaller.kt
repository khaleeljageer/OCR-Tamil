package com.jskaleel.vizhi_tamil.core.ocr

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Copies the bundled `tam`/`eng` traineddata from assets into the app's
 * `tessdata` directory. Single source of truth for the copy so the onboarding
 * "prepare OCR" step and the lazy on-demand init in the repository stay consistent.
 * The models only ever come from the APK/AAB — nothing is downloaded.
 */
@Singleton
class TrainedDataInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mutex = Mutex()

    /** Suspending, deduplicated install used on the OCR path. */
    suspend fun ensureInstalled(languages: List<String> = DEFAULT_LANGUAGES): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock { copyMissing(languages) }
        }

    /** True when every bundled model is already copied into tessdata. */
    fun isInstalled(languages: List<String> = DEFAULT_LANGUAGES): Boolean {
        val dir = File(context.filesDir, TESSDATA_DIR)
        return languages.all { File(dir, "$it.traineddata").let { f -> f.exists() && f.length() > 0L } }
    }

    private fun copyMissing(languages: List<String>): Result<Unit> {
        val tessDataDir = File(context.filesDir, TESSDATA_DIR).apply {
            if (!exists()) mkdirs()
        }
        return try {
            languages.forEach { lang -> copyLanguage(tessDataDir, lang) }
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    private fun copyLanguage(tessDataDir: File, lang: String) {
        val target = File(tessDataDir, "$lang.traineddata")
        if (target.exists() && target.length() > 0L) return
        // Copy to a temp file and rename, so an interrupted copy never leaves a
        // truncated model that would look "installed" on the next launch.
        val temp = File(tessDataDir, "$lang.traineddata.tmp")
        context.assets.open("$TESSDATA_DIR/$lang.traineddata").use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        if (!temp.renameTo(target)) throw IOException("Could not install $lang.traineddata")
    }

    companion object {
        const val TESSDATA_DIR = "tessdata"
        val DEFAULT_LANGUAGES = listOf("tam", "eng")
    }
}
