package com.focus_sentinel.app.domain.usecase

import com.focus_sentinel.app.domain.model.FocusMode
import com.focus_sentinel.app.domain.model.Session
import com.focus_sentinel.app.domain.model.SessionState
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusScoreTest {

    private val calc = FocusScoreCalculator()

    @Test
    fun perfectSessionScores100() {
        val s = Session(verifiedStudyMs = 3_600_000, wallClockMs = 3_600_000, distractionMs = 0, awayMs = 0)
        assertEquals(100, calc.calculate(s))
    }

    @Test
    fun zeroWallClockScores100() {
        val s = Session(verifiedStudyMs = 0, wallClockMs = 0, distractionMs = 0, awayMs = 0)
        assertEquals(100, calc.calculate(s))
    }

    @Test
    fun halfEfficiencyScores50() {
        val s = Session(verifiedStudyMs = 1_800_000, wallClockMs = 3_600_000, distractionMs = 0, awayMs = 0)
        assertEquals(50, calc.calculate(s))
    }

    @Test
    fun distractionReducesScore() {
        val clean = Session(verifiedStudyMs = 3_600_000, wallClockMs = 3_600_000, distractionMs = 0, awayMs = 0)
        val distracted = Session(verifiedStudyMs = 3_600_000, wallClockMs = 3_600_000, distractionMs = 360_000, awayMs = 0)
        assertTrue(calc.calculate(distracted) < calc.calculate(clean))
    }

    @Test
    fun scoreClampedToRange() {
        assertEquals(0, calc.calculate(0, 1_000, 1_000, 1_000))
        assertEquals(100, calc.calculate(1_000_000, 1_000, 0, 0))
    }

    @Test
    fun focusModeDoesNotAffectScore() {
        val smart = Session(verifiedStudyMs = 1_800_000, wallClockMs = 3_600_000, distractionMs = 0, awayMs = 0, focusMode = FocusMode.SMART)
        val strict = Session(verifiedStudyMs = 1_800_000, wallClockMs = 3_600_000, distractionMs = 0, awayMs = 0, focusMode = FocusMode.STRICT)
        assertEquals(calc.calculate(smart), calc.calculate(strict))
    }
}
