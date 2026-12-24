package com.focus_sentinel.app.domain.model

import java.time.Instant

enum class SessionState {
    READY,
    STUDYING,
    DISTRACTION_DETECTED,
    AWAY_FROM_DESK,
    ON_BREAK,
    CAMERA_UNAVAILABLE,
    SESSION_COMPLETED
}

enum class DetectionStatus {
    IDLE,
    STUDYING_ACTIVE,
    READING,
    WRITING,
    COMPUTER_STUDY,
    PHONE_INTERACTION,
    PHONE_DETECTED_IDLE,
    AWAY,
    SLEEPING,
    OBSTRUCTED,
    CAMERA_LOST,
    EXTENDED_DISTRACTION
}

enum class FocusMode {
    SMART,
    STRICT,
    EXAM,
    COMPUTER_STUDY,
    READING_WRITING,
    CUSTOM
}

enum class DistractionType {
    PHONE_INTERACTION,
    AWAY_FROM_DESK,
    CAMERA_OBSTRUCTION,
    CAMERA_LOST,
    PROLONGED_INACTIVITY,
    EXTENDED_DISTRACTION,
    MANUAL_OVERRIDE
}

data class Subject(
    val id: Long,
    val name: String,
    val color: String,
    val icon: String,
    val archived: Boolean = false,
    val dailyGoalMinutes: Int = 0,
    val weeklyGoalMinutes: Int = 0,
    val monthlyGoalMinutes: Int = 0
)

data class Session(
    val id: Long = 0,
    val subjectId: Long?,
    val startedAt: Long,
    val endedAt: Long? = null,
    val state: SessionState = SessionState.READY,
    val wallClockMs: Long = 0,
    val verifiedStudyMs: Long = 0,
    val distractionMs: Long = 0,
    val awayMs: Long = 0,
    val breakMs: Long = 0,
    val phonePickups: Int = 0,
    val focusMode: FocusMode = FocusMode.SMART,
    val notes: String? = null,
    val deleted: Boolean = false
)

data class DistractionEvent(
    val id: Long = 0,
    val sessionId: Long,
    val occurredAt: Long,
    val type: DistractionType,
    val durationMs: Long = 0,
    val resolved: Boolean = false,
    val corrected: Boolean = false
)

data class BreakSession(
    val id: Long = 0,
    val sessionId: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val type: String = "short",
    val planned: Boolean = true
)

data class DailyStats(
    val date: String,
    val verifiedStudyMs: Long = 0,
    val wallClockMs: Long = 0,
    val distractionMs: Long = 0,
    val awayMs: Long = 0,
    val sessionCount: Int = 0,
    val phonePickups: Int = 0
)
