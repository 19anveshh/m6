package com.m6.tracker.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.m6.tracker.M6Application
import com.m6.tracker.domain.LogicalDayClock
import java.util.concurrent.TimeUnit

/**
 * Scheduled for the exact 4:00 AM daily boundary so rollover runs automatically even if
 * the user hasn't opened M6 yet, then chains the next day's 4:00 AM trigger.
 */
class RolloverWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as M6Application
        val now = System.currentTimeMillis()
        app.repository.ensureTodayAndRollover(now)
        if (app.screenTimeTracker.hasUsageAccessPermission()) {
            val rawMinutes = app.screenTimeTracker.getTodayScreenTimeMinutes(now)
            app.repository.updateTodayScreenTime(rawMinutes, now)
        }
        scheduleNext4Am(applicationContext, now)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "m6_daily_4am_rollover"

        fun scheduleNext4Am(context: Context, nowMillis: Long = System.currentTimeMillis()) {
            val today = LogicalDayClock.logicalDateFor(nowMillis)
            val next4AmMillis = LogicalDayClock.nextDayStartMillis(today)
            val delayMillis = (next4AmMillis - nowMillis + 5_000L).coerceAtLeast(60_000L)

            val request = OneTimeWorkRequestBuilder<RolloverWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
