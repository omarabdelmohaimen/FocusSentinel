package com.focus_sentinel.app.domain.usecase

import com.focus_sentinel.app.domain.model.FocusMode
import com.focus_sentinel.app.domain.model.SessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTimerTest {

    @Test
    fun startSessionTransitionsToStudying() {
        val timer = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        assertEquals(SessionState.STUDYING, timer.currentState)
        assertTrue(timer.isRunning)
    }

    @Test
    fun countsOnlyVerifiedStudyTimeWhileStudying() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.pauseToDistraction(1000 + 60_000) // leaves STUDYING after 1 min
        assertEquals(60_000, t.verifiedStudyMs)
        assertEquals(60_000, t.wallClockMs)
    }

    @Test
    fun distractionPausesStudyTime() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.pauseToDistraction(1000 + 60_000)           // 1 min study
        t = t.resumeStudying(1000 + 90_000)               // 30s distraction, resume
        t = t.pauseToDistraction(1000 + 150_000)          // 1 more min study
        assertEquals(120_000, t.verifiedStudyMs)
        assertEquals(30_000, t.distractionMs)
        assertEquals(150_000 - 1000, t.wallClockMs)
    }

    @Test
    fun resumeContinuesStudyTime() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.pauseToDistraction(1000 + 60_000)
        t = t.resumeStudying(1000 + 90_000)
        t = t.pauseToAway(1000 + 150_000)
        assertEquals(120_000, t.verifiedStudyMs)
    }

    @Test
    fun endSessionSetsCompleted() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.endSession(1000 + 60_000)
        assertEquals(SessionState.SESSION_COMPLETED, t.currentState)
        assertTrue(t.isCompleted)
    }

    @Test
    fun snapshotAndRestorePreserveTime() {
        var t = SessionTimer.initial(FocusMode.STRICT).startSession(1000)
        t = t.pauseToDistraction(1000 + 120_000)
        val snap = t.snapshot()
        val restored = SessionTimer.initial(FocusMode.SMART).restore(snap, FocusMode.STRICT)
        assertEquals(FocusMode.STRICT, restored.focusMode)
        assertEquals(120_000, restored.verifiedStudyMs)
        assertEquals(SessionState.DISTRACTION_DETECTED, restored.currentState)
    }

    @Test
    fun phonePickupsIncrementOnDistraction() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.pauseToDistraction(2000)
        assertEquals(1, t.phonePickups)
    }

    @Test
    fun awayAndBreakTrackSeparately() {
        var t = SessionTimer.initial(FocusMode.SMART).startSession(1000)
        t = t.pauseToAway(1000 + 60_000)
        t = t.pauseToBreak(1000 + 90_000)
        t = t.resumeStudying(1000 + 120_000)
        assertEquals(30_000, t.awayMs)
        assertEquals(30_000, t.breakMs)
        assertEquals(60_000, t.verifiedStudyMs)
    }
}
