package com.bvmdebu.nodexa.core.store

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DraftsAndMarksTest {

    @Test
    fun `chat drafts round trip with newlines and backslashes`() {
        val drafts = mapOf(
            "c1" to "Hello\nsecond line = with equals",
            "g1" to "path\\to\\file",
            "c2" to "plain",
        )
        val encoded = encodeChatDrafts(drafts)
        val decoded = decodeChatDrafts(encoded)
        assertEquals(drafts, decoded)
    }

    @Test
    fun `empty drafts are omitted`() {
        val encoded = encodeChatDrafts(mapOf("c1" to "", "c2" to "hi"))
        assertTrue("c1" !in encoded)
        assertEquals(mapOf("c2" to "hi"), decodeChatDrafts(encoded))
    }

    @Test
    fun `chat seen marks round trip`() {
        val marks = mapOf("c1" to 1234L, "g1" to 999999999L)
        assertEquals(marks, decodeChatSeenMarks(encodeChatSeenMarks(marks)))
    }
}
