package com.babyai.com.voice

import java.util.Locale

/**
 * Auto-wake gate for "Baby" with a 3-second active-listening timeout.
 *
 * Behavior:
 * - In standby (`awaitingWakeWord == true`), only utterances containing the wake word
 *   ("Baby", "Hey Baby", "Hi Baby", "OK Baby", "बेबी", etc.) wake the assistant.
 *   Everything else is ignored.
 * - Once woken, active listening stays open for [ACTIVE_LISTEN_TIMEOUT_MS] (3,000 ms).
 * - If no speech/command arrives within 3 seconds (or 3 seconds after a turn/TTS finishes),
 *   active listening stops and returns to standby until the user calls "Baby" again.
 */
internal class WakeWordGate(
    private val activeTimeoutMs: Long = ACTIVE_LISTEN_TIMEOUT_MS
) {
    companion object {
        const val ACTIVE_LISTEN_TIMEOUT_MS = 3_000L

        private val WAKE_PREFIX_REGEX = Regex(
            """(?i)^(?:(?:hey|hi|hello|ok|okay|yo|listen|sun(?:o|iye)?|हे|हाय|हेलो|सुनो|सुनिए|अरे)\s+)*(?:baby|बेबी)(?:[\s,.:!।–-]+(.*))?$"""
        )

        private val WAKE_ANYWHERE_REGEX = Regex(
            """(?i)\b(?:baby|बेबी)\b"""
        )

        fun containsWakeWord(raw: String): Boolean {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return false
            return WAKE_PREFIX_REGEX.matches(trimmed) || WAKE_ANYWHERE_REGEX.containsMatchIn(trimmed)
        }

        /**
         * Strips the leading wake-word phrase (e.g. "Hey Baby, open YouTube" -> "open YouTube").
         * Returns "" if the user only said the wake word ("Baby" / "Hey Baby").
         */
        fun extractCommandAfterWake(raw: String): String {
            val trimmed = raw.trim()
            val match = WAKE_PREFIX_REGEX.matchEntire(trimmed)
            if (match != null) {
                return match.groupValues[1].trim()
            }
            return trimmed.replaceFirst(WAKE_ANYWHERE_REGEX, " ")
                .replace(Regex("""^[\s,.:!।–-]+"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }
    }

    data class GateDecision(
        val allowed: Boolean,
        val justWoke: Boolean,
        val forwardText: String
    )

    @Volatile
    var awaitingWakeWord: Boolean = true
        private set

    @Volatile
    private var lastActivityAtMs: Long = 0L

    fun activate(nowMs: Long = System.currentTimeMillis()) {
        awaitingWakeWord = false
        lastActivityAtMs = nowMs
    }

    fun enterStandby() {
        awaitingWakeWord = true
        lastActivityAtMs = 0L
    }

    fun touchActivity(nowMs: Long = System.currentTimeMillis()) {
        if (!awaitingWakeWord) {
            lastActivityAtMs = nowMs
        }
    }

    fun isTimedOut(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (awaitingWakeWord) return false
        return lastActivityAtMs > 0L && (nowMs - lastActivityAtMs) >= activeTimeoutMs
    }

    /**
     * Evaluates a spoken utterance against the wake-word gate.
     * - If active and not timed out: allows the utterance (stripping any redundant leading "Baby").
     * - If in standby (or timed out): only allows if the utterance contains "Baby".
     */
    fun evaluate(rawUtterance: String, nowMs: Long = System.currentTimeMillis()): GateDecision {
        val trimmed = rawUtterance.trim()
        if (trimmed.isEmpty()) {
            return GateDecision(allowed = false, justWoke = false, forwardText = "")
        }

        if (!awaitingWakeWord && isTimedOut(nowMs)) {
            awaitingWakeWord = true
        }

        if (awaitingWakeWord) {
            if (!containsWakeWord(trimmed)) {
                return GateDecision(allowed = false, justWoke = false, forwardText = "")
            }
            awaitingWakeWord = false
            lastActivityAtMs = nowMs
            val command = extractCommandAfterWake(trimmed)
            return GateDecision(allowed = true, justWoke = true, forwardText = command)
        }

        lastActivityAtMs = nowMs
        val cleaned = if (WAKE_PREFIX_REGEX.matches(trimmed)) {
            extractCommandAfterWake(trimmed)
        } else {
            trimmed
        }
        return GateDecision(allowed = true, justWoke = false, forwardText = cleaned)
    }
}
