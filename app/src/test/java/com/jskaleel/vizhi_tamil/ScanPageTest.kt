package com.jskaleel.vizhi_tamil

import com.jskaleel.vizhi_tamil.domain.model.ImageOCR
import com.jskaleel.vizhi_tamil.domain.model.ScanPage
import com.jskaleel.vizhi_tamil.domain.model.ScanPageCodec
import com.jskaleel.vizhi_tamil.domain.model.buildPagedText
import com.jskaleel.vizhi_tamil.domain.model.withPageText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanPageTest {

    @Test
    fun `pages slice the combined text exactly`() {
        val (text, pages) = buildPagedText(listOf("a", "b", "c"), listOf("ஒன்று", " இரண்டு ", "மூன்று"))
        assertEquals("ஒன்று\n\nஇரண்டு\n\nமூன்று", text)
        assertEquals(listOf("ஒன்று", "இரண்டு", "மூன்று"), pages.map { it.textOf(text) })
    }

    @Test
    fun `empty page keeps its slot without extra separators`() {
        val (text, pages) = buildPagedText(listOf("a", "b", "c"), listOf("one", "", "three"))
        assertEquals("one\n\nthree", text)
        assertEquals(3, pages.size)
        assertTrue(pages[1].range.isEmpty())
        assertEquals("three", pages[2].textOf(text))
    }

    @Test
    fun `editing one page shifts the following pages`() {
        val (text, pages) = buildPagedText(listOf("a", "b"), listOf("short", "second"))
        val scan = ImageOCR(text, 90, "now", "a", id = 1, pages = pages)
        val edited = scan.withPageText(0, "a much longer first page")
        assertEquals("a much longer first page\n\nsecond", edited.text)
        assertEquals("second", edited.pages[1].textOf(edited.text))
    }

    @Test
    fun `codec round-trips and rejects inconsistent data`() {
        val pages = listOf(ScanPage("/x/1.jpg", 0, 3), ScanPage("/x/2.jpg", 5, 9))
        val decoded = ScanPageCodec.decode(ScanPageCodec.encodeImages(pages), ScanPageCodec.encodeRanges(pages), 9)
        assertEquals(pages, decoded)
        // Ranges past the end of the text (e.g. text edited elsewhere) fall back to one page.
        assertTrue(ScanPageCodec.decode("/x/1.jpg", "0:50", 9).isEmpty())
        assertTrue(ScanPageCodec.decode("/x/1.jpg\n/x/2.jpg", "0:3", 9).isEmpty())
        assertTrue(ScanPageCodec.decode("", "", 9).isEmpty())
    }
}
