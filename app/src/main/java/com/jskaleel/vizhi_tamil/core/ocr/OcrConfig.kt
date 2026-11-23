package com.jskaleel.vizhi_tamil.core.ocr

import com.googlecode.tesseract.android.TessBaseAPI

/**
 * Fixed OCR configuration. These used to be user settings; they are now locked so
 * every user gets the same, well-tested behaviour:
 * - language: Tamil + English (both traineddata files ship inside the APK/AAB)
 * - page segmentation: automatic with orientation detection (the previous default)
 * - export: plain text (.txt)
 */
object OcrConfig {
    const val LANGUAGE = "tam+eng"
    const val PAGE_SEG_MODE = TessBaseAPI.PageSegMode.PSM_AUTO_OSD
    const val EXPORT_EXTENSION = "txt"
    const val EXPORT_MIME_TYPE = "text/plain"
}
