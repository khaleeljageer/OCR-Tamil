package com.jskaleel.vizhi_tamil

import android.net.Uri
import com.jskaleel.vizhi_tamil.core.input.ImageImporter
import java.io.IOException

/** ImageImporter for ViewModel tests; never touches the Android framework. */
class FakeImageImporter(
    var photoPaths: List<String> = listOf("/tmp/photo.jpg"),
    var pdfPages: ImageImporter.PdfPages = ImageImporter.PdfPages(listOf("/tmp/page1.jpg"), 1),
    var failPdf: Boolean = false,
) : ImageImporter {
    override suspend fun importImages(uris: List<Uri>): List<String> = photoPaths

    override suspend fun renderPdf(uri: Uri): ImageImporter.PdfPages {
        if (failPdf) throw IOException("bad pdf")
        return pdfPages
    }
}
