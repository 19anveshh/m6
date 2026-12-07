package com.m6.tracker

import android.app.Application
import com.m6.tracker.data.backup.BackupManager
import com.m6.tracker.data.local.datastore.M6Preferences
import com.m6.tracker.data.local.db.M6Database
import com.m6.tracker.data.repository.M6Repository
import com.m6.tracker.service.NotificationHelper
import com.m6.tracker.service.RolloverWorker
import com.m6.tracker.service.ScreenTimeTracker
import com.m6.tracker.service.UsageAlertWorker

class M6Application : Application() {
    lateinit var database: M6Database
        private set
    lateinit var preferences: M6Preferences
        private set
    lateinit var repository: M6Repository
        private set
    lateinit var backupManager: BackupManager
        private set
    lateinit var screenTimeTracker: ScreenTimeTracker
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)

        database = M6Database.getInstance(this)
        preferences = M6Preferences(this)
        val dao = database.m6Dao()

        repository = M6Repository(dao = dao, prefs = preferences)
        backupManager = BackupManager(context = this, dao = dao, prefs = preferences)
        screenTimeTracker = ScreenTimeTracker(this)

        UsageAlertWorker.schedule(this)
        RolloverWorker.scheduleNext4Am(this)
    }
}
