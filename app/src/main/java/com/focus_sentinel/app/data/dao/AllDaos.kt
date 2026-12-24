package com.focus_sentinel.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.focus_sentinel.app.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>): List<Long>

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)

    @Query("SELECT * FROM subjects WHERE archived = 0 ORDER BY name COLLATE NOCASE ASC")
    fun getActiveSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getById(id: Long): SubjectEntity?

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<StudySessionEntity>): List<Long>

    @Update
    suspend fun update(session: StudySessionEntity)

    @Delete
    suspend fun delete(session: StudySessionEntity)

    @Query("SELECT * FROM study_sessions WHERE deleted = 0 ORDER BY started_at DESC")
    fun getAllSessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE id = :id")
    suspend fun getById(id: Long): StudySessionEntity?

    @Query("""
        SELECT * FROM study_sessions
        WHERE deleted = 0 AND date(started_at, 'unixepoch') = date(:day, 'unixepoch')
        ORDER BY started_at DESC
    """)
    suspend fun getSessionsForDay(day: Long): List<StudySessionEntity>

    @Query("""
        SELECT * FROM study_sessions
        WHERE deleted = 0 AND started_at >= :from AND started_at <= :to
        ORDER BY started_at DESC
    """)
    suspend fun getSessionsBetween(from: Long, to: Long): List<StudySessionEntity>

    @Query("SELECT MAX(id) FROM study_sessions")
    suspend fun getCurrentSessionId(): Long?

    @Query("UPDATE study_sessions SET deleted = 1 WHERE id = :id")
    suspend fun softDelete(id: Long)

    @Transaction
    suspend fun deleteSessionAndRelated(id: Long) {
        deleteBySessionId(id)
        val session = getById(id)
        if (session != null) {
            delete(session)
        }
    }

    @Query("DELETE FROM distraction_events WHERE session_id = :id")
    suspend fun deleteBySessionId(id: Long)
}

@Dao
interface DistractionEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: DistractionEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<DistractionEventEntity>): List<Long>

    @Update
    suspend fun update(event: DistractionEventEntity)

    @Query("SELECT * FROM distraction_events WHERE session_id = :sessionId ORDER BY occurred_at DESC")
    fun getForSession(sessionId: Long): Flow<List<DistractionEventEntity>>

    @Query("SELECT * FROM distraction_events WHERE occurred_at >= :from AND occurred_at <= :to ORDER BY occurred_at DESC")
    suspend fun getBetween(from: Long, to: Long): List<DistractionEventEntity>

    @Query("SELECT COUNT(*) FROM distraction_events WHERE type = 'phone' AND occurred_at >= :from AND occurred_at <= :to")
    suspend fun countPhonePickupsBetween(from: Long, to: Long): Int
}

@Dao
interface BreakSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(breakSession: BreakSessionEntity): Long

    @Update
    suspend fun update(breakSession: BreakSessionEntity)

    @Query("SELECT * FROM break_sessions WHERE session_id = :sessionId ORDER BY started_at DESC")
    fun getForSession(sessionId: Long): Flow<List<BreakSessionEntity>>
}

@Dao
interface DailyStatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stat: DailyStatEntity)

    @Query("SELECT * FROM daily_stats WHERE date = :date")
    suspend fun getByDate(date: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats WHERE date >= :from AND date <= :to ORDER BY date ASC")
    suspend fun getRange(from: String, to: String): List<DailyStatEntity>
}

@Dao
interface DetectionEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: DetectionEventEntity)

    @Query("DELETE FROM detection_events WHERE occurred_at < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
}

@Dao
interface SettingsDao {
    // Generic key-value settings stored as rows
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(key: String, value: String)

    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun getValue(key: String): String?

    @Query("DELETE FROM settings WHERE key = :key")
    suspend fun deleteKey(key: String)
}
