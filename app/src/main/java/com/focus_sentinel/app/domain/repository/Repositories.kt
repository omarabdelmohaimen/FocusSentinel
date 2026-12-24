package com.focus_sentinel.app.domain.repository

import com.focus_sentinel.app.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    fun getAllSessions(): Flow<List<Session>>
    fun getSession(id: Long): Session?
    fun getSessionsBetween(from: Long, to: Long): List<Session>
    suspend fun startSession(subjectId: Long?, focusMode: FocusMode): Long
    suspend fun updateSessionState(id: Long, state: SessionState)
    suspend fun endSession(id: Long)
    suspend fun addTime(id: Long, verifiedStudyMs: Long, distractionMs: Long, awayMs: Long, phonePickups: Int)
    suspend fun deleteSession(id: Long)
    suspend fun saveSnapshot(id: Long, state: String, studyMs: Long, wallClockMs: Long)
    suspend fun loadSnapshot(id: Long): SessionSnapshot?
}

data class SessionSnapshot(
    val id: Long,
    val state: String,
    val verifiedStudyMs: Long,
    val wallClockMs: Long,
    val distractionMs: Long,
    val awayMs: Long,
    val updatedAt: Long
)

interface SubjectRepository {
    fun getActiveSubjects(): Flow<List<Subject>>
    suspend fun getSubject(id: Long): Subject?
    suspend fun insert(subject: Subject): Long
    suspend fun update(subject: Subject)
    suspend fun delete(id: Long)
    suspend fun seedDefaults()
}

interface SettingsRepository {
    suspend fun getString(key: String, default: String = ""): String
    suspend fun putString(key: String, value: String)
    suspend fun getInt(key: String, default: Int): Int
    suspend fun putInt(key: String, value: Int)
    suspend fun getBoolean(key: String, default: Boolean): Boolean
    suspend fun putBoolean(key: String, value: Boolean)
}

interface StatisticsRepository {
    fun getDailyStats(from: String, to: String): Flow<List<DailyStats>>
    fun getDistractionEvents(sessionId: Long): Flow<List<DistractionEvent>>
    fun getDistractionEventsBetween(from: Long, to: Long): List<DistractionEvent>
    fun getPhonePickupsBetween(from: Long, to: Long): Int
    suspend fun insertDistractionEvent(event: DistractionEvent): Long
    suspend fun getBreakSessions(sessionId: Long): Flow<List<BreakSession>>
    suspend fun insertBreakSession(bs: BreakSession): Long
}
