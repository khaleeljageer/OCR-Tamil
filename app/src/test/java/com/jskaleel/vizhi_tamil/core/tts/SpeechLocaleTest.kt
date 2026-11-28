package com.jskaleel.vizhi_tamil.core.tts

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechLocaleTest {

    @Test
    fun `tamil script picks the tamil voice`() {
        assertEquals(SpeechController.TAMIL, SpeechController.localeFor("இது ஒரு சோதனை."))
    }

    @Test
    fun `latin text picks the english voice`() {
        assertEquals(SpeechController.ENGLISH, SpeechController.localeFor("Electricity bill due."))
    }

    @Test
    fun `mixed sentence with any tamil is read with the tamil voice`() {
        assertEquals(SpeechController.TAMIL, SpeechController.localeFor("Bill எண் 42"))
    }
}
