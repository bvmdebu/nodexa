package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.AudioRoutes
import com.bvmdebu.nodexa.core.model.CallState
import com.bvmdebu.nodexa.core.model.MAX_QUICK_REPLIES
import com.bvmdebu.nodexa.core.model.callQualityProfile
import com.bvmdebu.nodexa.core.model.decodeQuickReplies
import com.bvmdebu.nodexa.core.model.encodeQuickReplies
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallFeaturesTest {

    @Test
    fun `quick replies decode encode and stay bounded`() {
        val parsed = decodeQuickReplies("  First  \n\nSecond\nThird\n")
        assertEquals(listOf("First", "Second", "Third"), parsed)
        assertEquals("First\nSecond\nThird", encodeQuickReplies(parsed))
        val capped = decodeQuickReplies((1..10).joinToString("\n") { "r$it" })
        assertEquals(MAX_QUICK_REPLIES, capped.size)
        assertEquals(120, decodeQuickReplies("x".repeat(300)).single().length)
        assertTrue(decodeQuickReplies("").isEmpty())
    }

    @Test
    fun `call quality profile maps audio and video presets`() {
        val voiceLow = callQualityProfile("Low", "High", video = false)
        assertEquals(8, voiceLow.audioBitrateKbps)
        assertNull(voiceLow.videoCodec)
        assertNull(voiceLow.videoFps)

        val videoNormal = callQualityProfile("Normal", "Medium", video = true)
        assertEquals(20, videoNormal.audioBitrateKbps)
        assertEquals("VP8", videoNormal.videoCodec)
        assertEquals(800, videoNormal.videoBitrateKbps)
        assertEquals(24, videoNormal.videoFps)
        assertEquals("640x360", videoNormal.videoResolution)

        val videoHigh = callQualityProfile("High", "High", video = true)
        assertEquals(64, videoHigh.audioBitrateKbps)
        assertEquals(1600, videoHigh.videoBitrateKbps)
        assertEquals("1280x720", videoHigh.videoResolution)
        assertEquals("320x240", callQualityProfile("Normal", "Low", true).videoResolution)
    }

    @Test
    fun `audio routes normalize`() {
        assertEquals(AudioRoutes.SPEAKER, AudioRoutes.normalize("speaker"))
        assertEquals(AudioRoutes.EARPIECE, AudioRoutes.normalize("bogus"))
        assertEquals(4, AudioRoutes.options.size)
    }

    @Test
    fun `call audio route defaults and switching`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.startCall("c1", video = false).getOrThrow()
        assertEquals(AudioRoutes.EARPIECE, client.audioRoute.value)
        assertFalse(client.speakerOn.value)
        client.toggleSpeaker()
        assertEquals(AudioRoutes.SPEAKER, client.audioRoute.value)
        assertTrue(client.speakerOn.value)
        client.setAudioRoute("Headset")
        assertEquals(AudioRoutes.HEADSET, client.audioRoute.value)
        assertFalse(client.speakerOn.value)
        client.endCall()
        assertEquals(AudioRoutes.EARPIECE, client.audioRoute.value)

        client.startCall("c1", video = true).getOrThrow()
        assertEquals(AudioRoutes.SPEAKER, client.audioRoute.value)
        assertTrue(client.speakerOn.value)
        client.endCall()
    }

    @Test
    fun `offline call waits without auto-answering`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.startCall("c3", video = false).getOrThrow()
        val call = client.calls.value!!
        assertTrue(call.waiting)
        assertEquals(CallState.RINGING, call.state)
        delay(1800)
        // Still waiting for the offline friend (stub auto-answers online friends after 1.5s).
        assertEquals(CallState.RINGING, client.calls.value?.state)
        client.endCall()
        assertNull(client.calls.value)
        val record = client.callLog.value.first()
        assertFalse(record.answered)
        assertTrue(record.outgoing)
        assertEquals(0, record.durationSeconds)
    }

    @Test
    fun `decline with message logs missed call and sends reply`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.simulateIncomingCall()
        val incoming = client.calls.value!!
        assertFalse(incoming.outgoing)
        client.declineCallWithMessage("Call you in 5 minutes.")
        assertNull(client.calls.value)
        val last = client.messages.value.getValue("c1").last()
        assertEquals("Call you in 5 minutes.", last.text)
        assertTrue(last.sentByMe)
        val record = client.callLog.value.first()
        assertFalse(record.answered)
        assertFalse(record.outgoing)
    }

    @Test
    fun `ring timeout marks waiting and incoming calls as missed`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage(), ringTimeoutMs = 120L)
        client.start()
        client.startCall("c3", video = false).getOrThrow()
        delay(350)
        assertNull(client.calls.value)
        val missedOutgoing = client.callLog.value.first()
        assertFalse(missedOutgoing.answered)
        assertTrue(missedOutgoing.outgoing)

        client.simulateIncomingCall()
        assertEquals(CallState.RINGING, client.calls.value?.state)
        delay(350)
        assertNull(client.calls.value)
        val missedIncoming = client.callLog.value.first()
        assertFalse(missedIncoming.answered)
        assertFalse(missedIncoming.outgoing)
    }

    @Test
    fun `online call becomes active and ends with answered record`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.startCall("c1", video = false).getOrThrow()
        assertFalse(client.calls.value!!.waiting)
        delay(1700)
        assertEquals(CallState.ACTIVE, client.calls.value?.state)
        client.endCall()
        val record = client.callLog.value.first()
        assertTrue(record.answered)
        assertTrue(record.outgoing)
    }
}
