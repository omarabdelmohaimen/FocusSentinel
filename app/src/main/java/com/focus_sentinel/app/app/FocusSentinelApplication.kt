package com.focus_sentinel.app.app

import android.app.Application
import com.focus_sentinel.app.data.db.AppDatabase
import com.focus_sentinel.app.data.db.seedDefaultSubjects
import com.focus_sentinel.app.domain.repository.RepositoryFactory
import com.focus_sentinel.app.util.DI
import timber.log.Timber

class FocusSentinelApplication : Application() {
    lateinit var repositoryFactory: RepositoryFactory
        private set

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        val db = AppDatabase.getDatabase(this)
        seedDefaultSubjects(db)
        repositoryFactory = RepositoryFactory(db)
        DI.repositoryFactory = repositoryFactory
    }
}
