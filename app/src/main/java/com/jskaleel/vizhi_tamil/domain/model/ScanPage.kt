package com.jskaleel.vizhi_tamil.domain.model

/**
 * One page of a multi-page (PDF) scan. The scan keeps a single combined text — so
 * read-aloud offsets, search, share and export work unchanged — and each page records
 * its own image plus the [start] (inclusive) / [end] (exclusive) slice of that text.
 * A page where no text was recognised has `start == end`.
 */
data class ScanPage(val imagePath: String, val start: Int, val end: Int) {
    val range: IntRange get() = start until end

    fun textOf(fullText: String): String = fullText.substring(start, end)
}

/** Separator placed between the text of two consecutive non-empty pages. */
const val PAGE_SEPARATOR = "\n\n"

/** Joins per-page texts into one string and returns each page's slice of it. */
fun buildPagedText(images: List<String>, texts: List<String>): Pair<String, List<ScanPage>> {
    require(images.size == texts.size) { "images and texts must line up" }
    val builder = StringBuilder()
    val pages = images.mapIndexed { index, image ->
        val text = texts[index].trim()
        if (text.isNotEmpty() && builder.isNotEmpty()) builder.append(PAGE_SEPARATOR)
        val start = builder.length
        builder.append(text)
        ScanPage(image, start, builder.length)
    }
    return builder.toString() to pages
}

/** Replaces the text of page [index] and re-derives every page's slice. */
fun ImageOCR.withPageText(index: Int, newText: String): ImageOCR {
    val texts = pages.map { it.textOf(text) }.toMutableList()
    texts[index] = newText
    val (combined, rebuilt) = buildPagedText(pages.map { it.imagePath }, texts)
    return copy(text = combined, pages = rebuilt)
}

/** Storage form of the page list: "start:end" per page, ';'-separated. */
object ScanPageCodec {
    private const val PAGE_DELIMITER = ";"
    private const val RANGE_DELIMITER = ":"
    private const val PATH_DELIMITER = "\n"

    fun encodeRanges(pages: List<ScanPage>): String =
        pages.joinToString(PAGE_DELIMITER) { "${it.start}$RANGE_DELIMITER${it.end}" }

    fun encodeImages(pages: List<ScanPage>): String = pages.joinToString(PATH_DELIMITER) { it.imagePath }

    /** Returns an empty list (→ single-page layout) if the stored data is missing or inconsistent. */
    fun decode(images: String, ranges: String, textLength: Int): List<ScanPage> {
        val paths = images.split(PATH_DELIMITER)
        val bounds = ranges.split(PAGE_DELIMITER).map { part ->
            part.split(RANGE_DELIMITER).mapNotNull { it.toIntOrNull() }
        }
        val valid = images.isNotBlank() && ranges.isNotBlank() && paths.size == bounds.size &&
            bounds.all { it.size == 2 && it[0] in 0..it[1] && it[1] <= textLength }
        return if (valid) paths.zip(bounds) { path, (start, end) -> ScanPage(path, start, end) } else emptyList()
    }
}
