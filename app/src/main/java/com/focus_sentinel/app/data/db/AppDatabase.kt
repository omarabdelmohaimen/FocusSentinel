package com.focus_sentinel.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.focus_sentinel.app.data.dao.*
import com.focus_sentinel.app.data.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        SubjectEntity::class,
        StudySessionEntity::class,
        DistractionEventEntity::class,
        BreakSessionEntity::class,
        DailyStatEntity::class,
        DetectionEventEntity::class,
        SettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun sessionDao(): SessionDao
    abstract fun distractionEventDao(): DistractionEventDao
    abstract fun breakSessionDao(): BreakSessionDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun detectionEventDao(): DetectionEventDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focus_sentinel_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun destroyInstance() {
            INSTANCE = null
        }
    }

    // Seed default subjects on first creation
    open val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS settings (key TEXT NOT NULL, value TEXT NOT NULL, PRIMARY KEY(key))"
            )
        }
    }
}

/**
 * One-shot seed of default subjects. Safe to call multiple times (idempotent by name).
 */
fun seedDefaultSubjects(db: AppDatabase) {
    db.seedScope.launch {
        val dao = db.subjectDao()
        val existing = dao.getAllSubjects().first()
        if (existing.isEmpty()) {
            dao.insertAll(listOf(
                SubjectEntity(name = "German", color = "#6C5CE7", icon = "language"),
                SubjectEntity(name = "MRCP Part 1", color = "#00B894", icon = "science"),
                SubjectEntity(name = "USMLE Step 1", color = "#E17055", icon = "science"),
                SubjectEntity(name = "General Study", color = "#74B9FF", icon = "book")
            ))
        }
    }
}
