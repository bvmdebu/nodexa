package com.bvmdebu.nodexa.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TonesTest {

    @Test
    fun `ringtones are five bundled ncs thirty second clips`() {
        assertEquals(5, ToneLibrary.ringtones.size)
        assertTrue(ToneLibrary.ringtones.all { it.ringtone && it.asset != null && it.credit != null })
        assertEquals("On & On", ToneLibrary.normalize("On & On", true))
        assertEquals("On & On", ToneLibrary.normalize("Midnight Echo", true))
        assertNotNull(ToneLibrary.asset("Sky High", true))
        assertNull(ToneLibrary.asset("Ping", false))
    }

    @Test
    fun `notification cues still synthesize valid wav`() {
        val wav = ToneLibrary.wav("Ping", false)
        assertTrue(wav.size > 44)
        assertEquals("RIFF", wav.copyOfRange(0, 4).decodeToString())
        assertEquals("WAVE", wav.copyOfRange(8, 12).decodeToString())
    }
}
