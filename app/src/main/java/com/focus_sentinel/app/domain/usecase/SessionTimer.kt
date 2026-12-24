package com.focus_sentinel.app.domain.usecase

import com.focus_sentinel.app.domain.model.*
import kotlin.math.max

/**
 * Single source of truth for the study timer state machine.
 *
 * Responsibilities:
 *  - Track wall-clock time separately from verified study time.
 *  - Transition between states based on detection status and user actions.
 *  - Only count verified productive study time when state == STUDYING.
 *  - Pause on confirmed distraction / away / camera unavailable.
 *  - Be safe to snapshot and restore (for crash / process death recovery).
 *
 * All time values are in milliseconds. The class is intentionally side-effect free
 * except for the exposed state; callers persist snapshots themselves.
 */
class SessionTimer private constructor(
    private val state: SessionState,
    private val startedAt: Long,          // epoch ms when session began (or 0)
    private val endedAt: Long?,           // epoch ms when session ended (or null)
    private val pausedAt: Long,           // epoch ms when last pause began (or 0)
    private val accumulatedWallClockMs: Long,
    private val accumulatedStudyMs: Long,
    private val accumulatedDistractionMs: Long,
    private val accumulatedAwayMs: Long,
    private val accumulatedBreakMs: Long,
    private val phonePickups: Int,
    private val lastStateEntryMs: Long,   // epoch ms when we entered current state
    private val focusMode: FocusMode
) {

    companion object {
        fun initial(focusMode: FocusMode = FocusMode.SMART): SessionTimer =
            SessionTimer(
                state = SessionState.READY,
                startedAt = 0,
                endedAt = null,
                pausedAt = 0,
                accumulatedWallClockMs = 0,
                accumulatedStudyMs = 0,
                accumulatedDistractionMs = 0,
                accumulatedAwayMs = 0,
                accumulatedBreakMs = 0,
                phonePickups = 0,
                lastStateEntryMs = 0,
                focusMode = focusMode
            )
    }

    // ---------- read-only derived values ----------

    val currentState: SessionState get() = state
    val isRunning: Boolean get() = state == SessionState.STUDYING
    val isCompleted: Boolean get() = state == SessionState.SESSION_COMPLETED

    /** Total wall-clock elapsed since session start (never pauses). */
    val wallClockMs: Long
        get() = if (startedAt > 0) {
            val end = endedAt ?: System.currentTimeMillis()
            max(0, end - startedAt)
        } else 0L

    /** Verified productive study time only. */
    val verifiedStudyMs: Long get() = accumulatedStudyMs + studySinceLastEvent()

    val distractionMs: Long get() = accumulatedDistractionMs + distractionSinceLastEvent()
    val awayMs: Long get() = accumulatedAwayMs + awaySinceLastEvent()
    val breakMs: Long get() = accumulatedBreakMs + breakSinceLastEvent()

    private fun now(): Long = System.currentTimeMillis()

    private fun elapsedSince(entry: Long, end: Long): Long = max(0, end - entry)

    private fun studySinceLastEvent(): Long =
        if (state == SessionState.STUDYING) elapsedSince(lastStateEntryMs, now()) else 0L

    private fun distractionSinceLastEvent(): Long =
        if (state == SessionState.DISTRACTION_DETECTED) elapsedSince(lastStateEntryMs, now()) else 0L

    private fun awaySinceLastEvent(): Long =
        if (state == SessionState.AWAY_FROM_DESK) elapsedSince(lastStateEntryMs, now()) else 0L

    private fun breakSinceLastEvent(): Long =
        if (state == SessionState.ON_BREAK) elapsedSince(lastStateEntryMs, now()) else 0L

    override fun toString(): String =
        "SessionTimer(state=$state, studyMs=$verifiedStudyMs, wallMs=$wallClockMs)"

    // ---------- transitions ----------

    fun startSession(now: Long): SessionTimer {
        require(state == SessionState.READY || state == SessionState.SESSION_COMPLETED) {
            "Cannot start session in state $state"
        }
        return copy(
            state = SessionState.STUDYING,
            startedAt = now,
            endedAt = null,
            pausedAt = 0,
            lastStateEntryMs = now
        )
    }

    fun pauseToDistraction(now: Long): SessionTimer =
        transitionTo(SessionState.DISTRACTION_DETECTED, now, phonePickups + 1)

    fun pauseToAway(now: Long): SessionTimer =
        transitionTo(SessionState.AWAY_FROM_DESK, now, phonePickups)

    fun pauseToBreak(now: Long): SessionTimer =
        transitionTo(SessionState.ON_BREAK, now, phonePickups)

    fun pauseToCameraUnavailable(now: Long): SessionTimer =
        transitionTo(SessionState.CAMERA_UNAVAILABLE, now, phonePickups)

    fun resumeStudying(now: Long): SessionTimer =
        transitionTo(SessionState.STUDYING, now, phonePickups)

    fun endSession(now: Long): SessionTimer =
        copy(
            state = SessionState.SESSION_COMPLETED,
            endedAt = now,
            lastStateEntryMs = now
        )

    private fun transitionTo(
        newState: SessionState,
        now: Long,
        newPhonePickups: Int
    ): SessionTimer {
        // Accumulate time spent in the previous state into the right bucket.
        val spent = elapsedSince(lastStateEntryMs, now)
        var aw = accumulatedWallClockMs
        var as = accumulatedStudyMs
        var ad = accumulatedDistractionMs
        var aa = accumulatedAwayMs
        var ab = accumulatedBreakMs

        when (state) {
            SessionState.STUDYING -> as += spent
            SessionState.DISTRACTION_DETECTED -> ad += spent
            SessionState.AWAY_FROM_DESK -> aa += spent
            SessionState.ON_BREAK -> ab += spent
            else -> { /* READY, CAMERA_UNAVAILABLE, COMPLETED */ }
        }
        // Wall clock accumulates continuously from startedAt; handled by wallClockMs getter.
        // We still track it here for snapshot consistency but the getter is authoritative.
        aw += spent

        return copy(
            state = newState,
            pausedAt = now,
            accumulatedWallClockMs = aw,
            accumulatedStudyMs = as,
            accumulatedDistractionMs = ad,
            accumulatedAwayMs = aa,
            accumulatedBreakMs = ab,
            phonePickups = newPhonePickups,
            lastStateEntryMs = now
        )
    }

    // ---------- snapshot / restore ----------

    data class Snapshot(
        val state: String,
        val startedAt: Long,
        val endedAt: Long?,
        val pausedAt: Long,
        val accumulatedWallClockMs: Long,
        val accumulatedStudyMs: Long,
        val accumulatedDistractionMs: Long,
        val accumulatedAwayMs: Long,
        val accumulatedBreakMs: Long,
        val phonePickups: Int,
        val lastStateEntryMs: Long,
        val focusMode: String
    )

    fun snapshot(): Snapshot =
        Snapshot(
            state.name, startedAt, endedAt, pausedAt, accumulatedWallClockMs, accumulatedStudyMs,
            accumulatedDistractionMs, accumulatedAwayMs, accumulatedBreakMs,
            phonePickups, lastStateEntryMs, focusMode.name
        )

    fun restore(snapshot: Snapshot, focusMode: FocusMode): SessionTimer {
        val st = SessionState.valueOf(snapshot.state)
        return SessionTimer(
            state = st,
            startedAt = snapshot.startedAt,
            endedAt = snapshot.endedAt,
            pausedAt = snapshot.pausedAt,
            accumulatedWallClockMs = snapshot.accumulatedWallClockMs,
            accumulatedStudyMs = snapshot.accumulatedStudyMs,
            accumulatedDistractionMs = snapshot.accumulatedDistractionMs,
            accumulatedAwayMs = snapshot.accumulatedAwayMs,
            accumulatedBreakMs = snapshot.accumulatedBreakMs,
            phonePickups = snapshot.phonePickups,
            lastStateEntryMs = snapshot.lastStateEntryMs,
            focusMode = focusMode
        )
    }

    private fun copy(
        state: SessionState = this.state,
        startedAt: Long = this.startedAt,
        endedAt: Long? = this.endedAt,
        pausedAt: Long = this.pausedAt,
        accumulatedWallClockMs: Long = this.accumulatedWallClockMs,
        accumulatedStudyMs: Long = this.accumulatedStudyMs,
        accumulatedDistractionMs: Long = this.accumulatedDistractionMs,
        accumulatedAwayMs: Long = this.accumulatedAwayMs,
        accumulatedBreakMs: Long = this.accumulatedBreakMs,
        phonePickups: Int = this.phonePickups,
        lastStateEntryMs: Long = this.lastStateEntryMs,
        focusMode: FocusMode = this.focusMode
    ): SessionTimer = SessionTimer(
        state, startedAt, endedAt, pausedAt, accumulatedWallClockMs, accumulatedStudyMs,
        accumulatedDistractionMs, accumulatedAwayMs, accumulatedBreakMs,
        phonePickups, lastStateEntryMs, focusMode
    )
}

/**
 * Configuration for detection sensitivity and grace periods.
 */
data class DetectionConfig(
    val phoneConfidenceThreshold: Float = 0.6f,
    val humanPresenceThreshold: Float = 0.5f,
    val awayGracePeriodMs: Long = 30_000,          // 30s before away alarm
    val distractionConfirmMs: Long = 2_000,        // 2s to confirm phone interaction
    val resumeConfirmMs: Long = 3_000,             // 3s of studying before resume
    val obstructionDarknessMs: Long = 5_000,       // 5s of darkness = obstruction
    val inactivityMs: Long = 300_000,              // 5min inactivity = sleeping
    val autoStart: Boolean = true,
    val dimScreen: Boolean = false,
    val batteryMode: BatteryMode = BatteryMode.BALANCED
)

enum class BatteryMode { BALANCED, BATTERY_SAVING, HIGH_ACCURACY }
