package io.github.esnihil.qloq.qloq.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class VoiceAutoReadTrackerTest {
    @Test
    fun `unmarked conversation consumes false`() {
        val tracker = VoiceAutoReadTracker()
        assertFalse(tracker.consumeVoiceTurn(Uuid.random()))
    }

    @Test
    fun `marked voice turn is consumed once and then cleared`() {
        val tracker = VoiceAutoReadTracker()
        val id = Uuid.random()

        tracker.markVoiceTurn(id)

        assertTrue(tracker.consumeVoiceTurn(id))
        assertFalse(tracker.consumeVoiceTurn(id))
    }

    @Test
    fun `clearTurn prevents auto-read for cancelled or typed turn`() {
        val tracker = VoiceAutoReadTracker()
        val id = Uuid.random()

        tracker.markVoiceTurn(id)
        tracker.clearTurn(id)

        assertFalse(tracker.consumeVoiceTurn(id))
    }

    @Test
    fun `conversations are tracked independently`() {
        val tracker = VoiceAutoReadTracker()
        val convA = Uuid.random()
        val convB = Uuid.random()

        tracker.markVoiceTurn(convA)

        assertFalse(tracker.consumeVoiceTurn(convB))
        assertTrue(tracker.consumeVoiceTurn(convA))
        assertFalse(tracker.consumeVoiceTurn(convA))
    }

    @Test
    fun `re-marking after consume works for subsequent voice turns`() {
        val tracker = VoiceAutoReadTracker()
        val id = Uuid.random()

        tracker.markVoiceTurn(id)
        assertTrue(tracker.consumeVoiceTurn(id))
        assertFalse(tracker.consumeVoiceTurn(id))

        tracker.markVoiceTurn(id)
        assertTrue(tracker.consumeVoiceTurn(id))
    }
}
