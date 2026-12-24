package com.focus_sentinel.app.domain.usecase

import com.focus_sentinel.app.domain.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Transparent Focus Score: 0-100 based on actual measured efficiency and distraction patterns.
 *
 * Formula (fully documented, no hidden AI):
 *   efficiency = verifiedStudyMs / wallClockMs            (0..1)
 *   distractionPenalty = distractionMs / wallClockMs      (0..1)
 *   awayPenalty = awayMs / wallClockMs                    (0..1)
 *   raw = 100 * efficiency * (1 - 0.5*distractionPenalty) * (1 - 0.3*awayPenalty)
 *   clamped to 0..100, rounded to int.
 *
 * Measured vs inferred is explicit: all inputs come from verified detection events.
 */
class FocusScoreCalculator {

    fun calculate(verifiedStudyMs: Long, wallClockMs: Long, distractionMs: Long, awayMs: Long): Int {
        if (wallClockMs <= 0) return 100
        val efficiency = verifiedStudyMs.toDouble() / wallClockMs
        val distractionPenalty = distractionMs.toDouble() / wallClockMs
        val awayPenalty = awayMs.toDouble() / wallClockMs
        val raw = 100.0 * efficiency *
            (1.0 - 0.5 * distractionPenalty) *
            (1.0 - 0.3 * awayPenalty)
        return (coerce(raw, 0.0, 100.0)).roundToInt()
    }

    fun calculate(session: Session): Int =
        calculate(session.verifiedStudyMs, session.wallClockMs, session.distractionMs, session.awayMs)

    private fun coerce(v: Double, lo: Double, hi: Double): Double = max(lo, min(hi, v))
    private fun max(a: Double, b: Double): Double = if (a >= b) a else b
    private fun min(a: Double, b: Double): Double = if (a <= b) a else b
}

/**
 * Locally-computed study coach insights. No external AI API required.
 */
class StudyCoach {

    data class Insight(
        val title: String,
        val body: String,
        val type: InsightType,
        val actionable: Boolean
    )

    enum class InsightType { PRODUCTIVITY, DISTRACTION, CONSISTENCY, BREAK, ACHIEVEMENT }

    fun generateInsights(
        sessions: List<Session>,
        dailyStats: List<DailyStats>,
        distractionEvents: List<DistractionEvent>
    ): List<Insight> {
        val insights = mutableListOf<Insight>()
        if (sessions.isEmpty()) {
            insights.add(Insight(
                "Get started", "Launch your first focus session to begin building your study streak.",
                InsightType.ACHIEVEMENT, true))
            return insights
        }

        // Most productive hours
        val hourStudy = mutableMapOf<Int, Long>()
        for (s in sessions) {
            if (s.verifiedStudyMs > 0 && s.startedAt > 0) {
                val h = Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault()).hour
                hourStudy[h] = (hourStudy[h] ?: 0) + s.verifiedStudyMs
            }
        }
        val bestHour = hourStudy.entries.maxByOrNull { it.value }?.key
        if (bestHour != null) {
            insights.add(Insight(
                "Your most productive hours",
                "You tend to study most effectively around ${bestHour}:00. Try scheduling deep work then.",
                InsightType.PRODUCTIVITY, false))
        }

        // Phone distraction time today
        val today = DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.now())
        val todayDistractionMs = distractionEvents.filter {
            DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(it.occurredAt)) == today
        }.sumOf { it.durationMs }
        if (todayDistractionMs > 60_000) {
            insights.add(Insight(
                "Phone distractions today",
                "Phone interactions accounted for ${todayDistractionMs / 60_000} minutes of lost study time today.",
                InsightType.DISTRACTION, true))
        }

        // Longest uninterrupted session this week
        val weekAgo = Instant.now().minusSeconds(7 * 86400).toEpochMilli()
        val thisWeek = sessions.filter { it.startedAt >= weekAgo && it.verifiedStudyMs > 0 }
        val longest = thisWeek.maxByOrNull { it.verifiedStudyMs }
        if (longest != null) {
            insights.add(Insight(
                "Longest uninterrupted session this week",
                "${longest.verifiedStudyMs / 60_000} minutes of verified study time.",
                InsightType.ACHIEVEMENT, false))
        }

        // Distraction after extended sessions
        val longSessionDistractions = distractionEvents.count { it.durationMs > 300_000 }
        if (longSessionDistractions > 2) {
            insights.add(Insight(
                "Distractions after long sessions",
                "You are most frequently distracted after extended study sessions. Consider scheduled breaks.",
                InsightType.BREAK, true))
        }

        // Streak
        val streak = computeStreak(dailyStats)
        if (streak > 0) {
            insights.add(Insight(
                "Current study streak",
                "$streak day${if (streak > 1) "s" else ""} of verified study time. Keep it going!",
                InsightType.CONSISTENCY, false))
        }

        return insights
    }

    private fun computeStreak(dailyStats: List<DailyStats>): Int {
        val studyDays = dailyStats.filter { it.verifiedStudyMs > 0 }
            .map { it.date }.toSortedSet()
        if (studyDays.isEmpty()) return 0
        var streak = 0
        var check = java.time.LocalDate.now()
        while (studyDays.contains(check.toString())) {
            streak++
            check = check.minusDays(1)
        }
        return streak
    }

    fun weeklySummary(sessions: List<Session>): String {
        val total = sessions.sumOf { it.verifiedStudyMs }
        val count = sessions.count { it.verifiedStudyMs > 0 }
        return "This week: ${total / 60_000} verified study minutes across $count sessions."
    }
}
