package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.ToxId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToxIdTest {

    private val valid =
        "4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839"

    @Test
    fun parseAcceptsValidId() {
        val parsed = ToxId.parse(valid).getOrNull()
        assertEquals(valid, parsed?.value)
        assertEquals(valid.take(64), parsed?.publicKey)
    }

    @Test
    fun parseToleratesSpacingAndCase() {
        val spaced = valid.chunked(8).joinToString(":").lowercase()
        assertEquals(valid, ToxId.parse(spaced).getOrNull()?.value)
    }

    @Test
    fun parseRejectsWrongLength() {
        assertTrue(ToxId.parse(valid.dropLast(1)).isFailure)
        assertNull(ToxId.parse(valid.dropLast(1)).getOrNull())
    }

    @Test
    fun parseRejectsNonHex() {
        val bad = valid.dropLast(1) + "G"
        assertTrue(ToxId.parse(bad).isFailure)
    }
}
