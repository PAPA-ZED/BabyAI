package com.babyai.com

import com.babyai.com.voice.WakeWordGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordGateTest {

    @Test
    fun standbyIgnoresSpeechWithoutBabyWakeWord() {
        val gate = WakeWordGate()
        assertTrue(gate.awaitingWakeWord)

        val ignored = gate.evaluate("open YouTube", nowMs = 1_000L)
        assertFalse(ignored.allowed)
        assertFalse(ignored.justWoke)
        assertTrue(gate.awaitingWakeWord)
    }

    @Test
    fun wakeWordOnlyEntersActiveListening() {
        val gate = WakeWordGate()
        val woke = gate.evaluate("Hey Baby", nowMs = 1_000L)
        assertTrue(woke.allowed)
        assertTrue(woke.justWoke)
        assertEquals("", woke.forwardText)
        assertFalse(gate.awaitingWakeWord)

        // Follow-up within 3 seconds is allowed without repeating "Baby"
        val followUp = gate.evaluate("open YouTube", nowMs = 3_500L)
        assertTrue(followUp.allowed)
        assertFalse(followUp.justWoke)
        assertEquals("open YouTube", followUp.forwardText)
    }

    @Test
    fun wakeWordWithInlineCommandForwardsCommand() {
        val gate = WakeWordGate()
        val woke = gate.evaluate("Baby, play music", nowMs = 1_000L)
        assertTrue(woke.allowed)
        assertTrue(woke.justWoke)
        assertEquals("play music", woke.forwardText)
        assertFalse(gate.awaitingWakeWord)
    }

    @Test
    fun hindiWakeWordWakesAndForwardsCommand() {
        val gate = WakeWordGate()
        val woke = gate.evaluate("बेबी गाना चलाओ", nowMs = 1_000L)
        assertTrue(woke.allowed)
        assertTrue(woke.justWoke)
        assertEquals("गाना चलाओ", woke.forwardText)
    }

    @Test
    fun threeSecondTimeoutStopsListeningUntilBabyIsCalledAgain() {
        val gate = WakeWordGate()
        gate.evaluate("Baby", nowMs = 1_000L)
        assertFalse(gate.awaitingWakeWord)

        // 3,000 ms later -> timed out, must ignore non-wake speech
        val afterTimeout = gate.evaluate("open settings", nowMs = 4_000L)
        assertFalse(afterTimeout.allowed)
        assertTrue(gate.awaitingWakeWord)

        // Calling "Baby" again wakes it back up
        val wokenAgain = gate.evaluate("Baby open settings", nowMs = 5_000L)
        assertTrue(wokenAgain.allowed)
        assertTrue(wokenAgain.justWoke)
        assertEquals("open settings", wokenAgain.forwardText)
        assertFalse(gate.awaitingWakeWord)
    }
}
