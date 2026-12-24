package com.focus_sentinel.app.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["color"]), Index(value = ["archived"])]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: String = "#FFB800",
    @ColumnInfo(name = "icon") val icon: String = "book",
    @ColumnInfo(name = "created_at") val createdAt: Long = Instant.now().toEpochMilli(),
    @ColumnInfo(name = "archived") val archived: Boolean = false,
    @ColumnInfo(name = "daily_goal_minutes") val dailyGoalMinutes: Int = 0,
    @ColumnInfo(name = "weekly_goal_minutes") val weeklyGoalMinutes: Int = 0,
    @ColumnInfo(name = "monthly_goal_minutes") val monthlyGoalMinutes: Int = 0
)

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["subject_id"]),
        Index(value = ["started_at"]),
        Index(value = ["ended_at"]),
        Index(value = ["state"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long?,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long?,
    @ColumnInfo(name = "state") val state: String = "ready", // ready, studying, distraction, away, break, camera_unavailable, completed
    @ColumnInfo(name = "wall_clock_ms") val wallClockMs: Long = 0,
    @ColumnInfo(name = "verified_study_ms") val verifiedStudyMs: Long = 0,
    @ColumnInfo(name = "distraction_ms") val distractionMs: Long = 0,
    @ColumnInfo(name = "away_ms") val awayMs: Long = 0,
    @ColumnInfo(name = "break_ms") val breakMs: Long = 0,
    @ColumnInfo(name = "phone_pickups") val phonePickups: Int = 0,
    @ColumnInfo(name = "focus_mode") val focusMode: String = "smart",
    @ColumnInfo(name = "notes") val notes: String? = null,
    @ColumnInfo(name = "deleted") val deleted: Boolean = false
)

@Entity(
    tableName = "distraction_events",
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["occurred_at"]),
        Index(value = ["type"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = StudySessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DistractionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "type") val type: String = "phone", // phone, away, obstruction, inactivity, manual_override
    @ColumnInfo(name = "duration_ms") val durationMs: Long = 0,
    @ColumnInfo(name = "resolved") val resolved: Boolean = false,
    @ColumnInfo(name = "corrected") val corrected: Boolean = false
)

@Entity(
    tableName = "break_sessions",
    indices = [Index(value = ["session_id"]), Index(value = ["started_at"])],
    foreignKeys = [
        ForeignKey(
            entity = StudySessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class BreakSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long?,
    @ColumnInfo(name = "type") val type: String = "short", // short, long
    @ColumnInfo(name = "planned") val planned: Boolean = true
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val date: String, // yyyy-MM-dd
    @ColumnInfo(name = "verified_study_ms") val verifiedStudyMs: Long = 0,
    @ColumnInfo(name = "wall_clock_ms") val wallClockMs: Long = 0,
    @ColumnInfo(name = "distraction_ms") val distractionMs: Long = 0,
    @ColumnInfo(name = "away_ms") val awayMs: Long = 0,
    @ColumnInfo(name = "session_count") val sessionCount: Int = 0,
    @ColumnInfo(name = "phone_pickups") val phonePickups: Int = 0
)

@Entity(tableName = "detection_events")
data class DetectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "event_type") val eventType: String,
    @ColumnInfo(name = "confidence") val confidence: Float = 0f,
    @ColumnInfo(name = "details") val details: String? = null
)

@Entity(tableName = "settings", primaryKeys = ["key"])
data class SettingsEntity(
    @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String
)
