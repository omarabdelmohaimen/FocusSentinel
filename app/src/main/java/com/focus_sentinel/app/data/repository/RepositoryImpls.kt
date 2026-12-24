package com.focus_sentinel.app.data.repository

import android.content.Context
import com.focus_sentinel.app.data.dao.*
import com.focus_sentinel.app.data.db.AppDatabase
import com.focus_sentinel.app.data.entity.*
import com.focus_sentinel.app.domain.model.*
import com.focus_sentinel.app.domain.repository.*
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest

class SessionRepositoryImpl(
    private val sessionDao: SessionDao,
    private val distractionEventDao: DistractionEventDao,
    private val breakSessionDao: BreakSessionDao
) : SessionRepository {

    override fun getAllSessions(): Flow<List<Session>> =
        sessionDao.getAllSessions().map { it.map { toDomain(it) } }

    override fun getSession(id: Long): Session? {
        val e = sessionDao.getById(id) ?: return null
        return toDomain(e)
    }

    override fun getSessionsBetween(from: Long, to: Long): List<Session> =
        sessionDao.getSessionsBetween(from, to).map { toDomain(it) }

    override suspend fun startSession(subjectId: Long?, focusMode: FocusMode): Long {
        val now = System.currentTimeMillis()
        val entity = StudySessionEntity(
            subjectId = subjectId,
            startedAt = now,
            state = SessionState.STUDYING.name,
            focusMode = focusMode.name
        )
        return sessionDao.insert(entity)
    }

    override suspend fun updateSessionState(id: Long, state: SessionState) {
        val e = sessionDao.getById(id) ?: return
        sessionDao.update(e.copy(state = state.name))
    }

    override suspend fun endSession(id: Long) {
        val e = sessionDao.getById(id) ?: return
        sessionDao.update(e.copy(
            state = SessionState.SESSION_COMPLETED.name,
            endedAt = System.currentTimeMillis()
        ))
    }

    override suspend fun addTime(
        id: Long, verifiedStudyMs: Long, distractionMs: Long, awayMs: Long, phonePickups: Int
    ) {
        val e = sessionDao.getById(id) ?: return
        sessionDao.update(e.copy(
            verifiedStudyMs = e.verifiedStudyMs + verifiedStudyMs,
            distractionMs = e.distractionMs + distractionMs,
            awayMs = e.awayMs + awayMs,
            phonePickups = e.phonePickups + phonePickups
        ))
    }

    override suspend fun deleteSession(id: Long) {
        sessionDao.softDelete(id)
    }

    override suspend fun saveSnapshot(
        id: Long, state: String, studyMs: Long, wallClockMs: Long
    ) {
        val e = sessionDao.getById(id) ?: return
        sessionDao.update(e.copy(
            state = state,
            verifiedStudyMs = studyMs,
            wallClockMs = wallClockMs
        ))
    }

    override suspend fun loadSnapshot(id: Long): SessionSnapshot? {
        val e = sessionDao.getById(id) ?: return null
        return SessionSnapshot(
            id = e.id,
            state = e.state,
            verifiedStudyMs = e.verifiedStudyMs,
            wallClockMs = e.wallClockMs,
            distractionMs = e.distractionMs,
            awayMs = e.awayMs,
            updatedAt = e.startedAt
        )
    }

    private fun toDomain(e: StudySessionEntity): Session =
        Session(
            id = e.id,
            subjectId = e.subjectId,
            startedAt = e.startedAt,
            endedAt = e.endedAt,
            state = SessionState.valueOf(e.state),
            wallClockMs = e.wallClockMs,
            verifiedStudyMs = e.verifiedStudyMs,
            distractionMs = e.distractionMs,
            awayMs = e.awayMs,
            breakMs = e.breakMs,
            phonePickups = e.phonePickups,
            focusMode = FocusMode.valueOf(e.focusMode),
            notes = e.notes,
            deleted = e.deleted
        )
}

class SubjectRepositoryImpl(private val subjectDao: SubjectDao) : SubjectRepository {
    override fun getActiveSubjects(): Flow<List<Subject>> =
        subjectDao.getActiveSubjects().map { it.map { toDomain(it) } }

    override suspend fun getSubject(id: Long): Subject? {
        val e = subjectDao.getById(id) ?: return null
        return toDomain(e)
    }

    override suspend fun insert(subject: Subject): Long =
        subjectDao.insert(toEntity(subject))

    override suspend fun update(subject: Subject) {
        subjectDao.update(toEntity(subject))
    }

    override suspend fun delete(id: Long) {
        subjectDao.deleteById(id)
    }

    override suspend fun seedDefaults() {
        // handled by db seed; kept for API symmetry
    }

    private fun toDomain(e: SubjectEntity): Subject =
        Subject(
            id = e.id, name = e.name, color = e.color, icon = e.icon,
            archived = e.archived, dailyGoalMinutes = e.dailyGoalMinutes,
            weeklyGoalMinutes = e.weeklyGoalMinutes, monthlyGoalMinutes = e.monthlyGoalMinutes
        )

    private fun toEntity(s: Subject): SubjectEntity =
        SubjectEntity(
            id = s.id, name = s.name, color = s.color, icon = s.icon,
            archived = s.archived, dailyGoalMinutes = s.dailyGoalMinutes,
            weeklyGoalMinutes = s.weeklyGoalMinutes, monthlyGoalMinutes = s.monthlyGoalMinutes
        )
}

class SettingsRepositoryImpl(private val settingsDao: SettingsDao) : SettingsRepository {
    override suspend fun getString(key: String, default: String): String =
        settingsDao.getValue(key) ?: default

    override suspend fun putString(key: String, value: String) {
        settingsDao.insert(key, value)
    }

    override suspend fun getInt(key: String, default: Int): Int {
        val v = settingsDao.getValue(key)
        return v?.toIntOrNull() ?: default
    }

    override suspend fun putInt(key: String, value: Int) {
        settingsDao.insert(key, value.toString())
    }

    override suspend fun getBoolean(key: String, default: Boolean): Boolean {
        val v = settingsDao.getValue(key)
        return v?.toBooleanOrNull() ?: default
    }

    override suspend fun putBoolean(key: String, value: Boolean) {
        settingsDao.insert(key, value.toString())
    }
}

class StatisticsRepositoryImpl(
    private val distractionEventDao: DistractionEventDao,
    private val breakSessionDao: BreakSessionDao,
    private val dailyStatDao: DailyStatDao
) : StatisticsRepository {

    override fun getDailyStats(from: String, to: String): Flow<List<DailyStats>> =
        flow { emit(dailyStatDao.getRange(from, to).map { toDomain(it) }) }

    override fun getDistractionEvents(sessionId: Long): Flow<List<DistractionEvent>> =
        distractionEventDao.getForSession(sessionId).map { it.map { toDomain(it) } }

    override fun getDistractionEventsBetween(from: Long, to: Long): List<DistractionEvent> =
        distractionEventDao.getBetween(from, to).map { toDomain(it) }

    override fun getPhonePickupsBetween(from: Long, to: Long): Int =
        distractionEventDao.countPhonePickupsBetween(from, to)

    override suspend fun insertDistractionEvent(event: DistractionEvent): Long =
        distractionEventDao.insert(toEntity(event))

    override fun getBreakSessions(sessionId: Long): Flow<List<BreakSession>> =
        breakSessionDao.getForSession(sessionId).map { it.map { toDomain(it) } }

    override suspend fun insertBreakSession(bs: BreakSession): Long =
        breakSessionDao.insert(toEntity(bs))

    private fun toDomain(e: DistractionEventEntity): DistractionEvent =
        DistractionEvent(
            id = e.id, sessionId = e.sessionId, occurredAt = e.occurredAt,
            type = DistractionType.valueOf(e.type), durationMs = e.durationMs,
            resolved = e.resolved, corrected = e.corrected
        )

    private fun toEntity(e: DistractionEvent): DistractionEventEntity =
        DistractionEventEntity(
            id = e.id, sessionId = e.sessionId, occurredAt = e.occurredAt,
            type = e.type.name, durationMs = e.durationMs,
            resolved = e.resolved, corrected = e.corrected
        )

    private fun toDomain(e: DailyStatEntity): DailyStats =
        DailyStats(
            date = e.date, verifiedStudyMs = e.verifiedStudyMs, wallClockMs = e.wallClockMs,
            distractionMs = e.distractionMs, awayMs = e.awayMs,
            sessionCount = e.sessionCount, phonePickups = e.phonePickups
        )

    private fun toEntity(bs: BreakSession): BreakSessionEntity =
        BreakSessionEntity(
            id = bs.id, sessionId = bs.sessionId, startedAt = bs.startedAt,
            endedAt = bs.endedAt, type = bs.type, planned = bs.planned
        )

    private fun toDomain(e: BreakSessionEntity): BreakSession =
        BreakSession(
            id = e.id, sessionId = e.sessionId, startedAt = e.startedAt,
            endedAt = e.endedAt, type = e.type, planned = e.planned
        )
}

/** Factory to wire repositories with a database instance. */
class RepositoryFactory(private val db: AppDatabase) {
    val session: SessionRepository = SessionRepositoryImpl(db.sessionDao(), db.distractionEventDao(), db.breakSessionDao())
    val subject: SubjectRepository = SubjectRepositoryImpl(db.subjectDao())
    val settings: SettingsRepository = SettingsRepositoryImpl(db.settingsDao())
    val statistics: StatisticsRepository = StatisticsRepositoryImpl(db.distractionEventDao(), db.breakSessionDao(), db.dailyStatDao())
}
