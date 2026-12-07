package com.m6.tracker.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.m6.tracker.M6Application
import com.m6.tracker.domain.RolloverEngine
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class UsageAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as M6Application
        val now = System.currentTimeMillis()
        val todayLog = app.repository.ensureTodayAndRollover(now)

        if (app.screenTimeTracker.hasUsageAccessPermission()) {
            val rawMinutes = app.screenTimeTracker.getTodayScreenTimeMinutes(now)
            app.repository.updateTodayScreenTime(rawMinutes, now)
            val state = app.repository.activeTimerState.first()
            val offset = if (state.screenTimeOffsetDate == todayLog.logicalDate) state.screenTimeOffsetMinutes else 0
            val usedMinutes = (rawMinutes + offset).coerceAtLeast(0)

            if (usedMinutes >= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES &&
                state.screenAlert2h30SentDate != todayLog.logicalDate
            ) {
                NotificationHelper.sendScreenTimeWarning(
                    context = applicationContext,
                    isLimitReached = true,
                    usedMinutes = usedMinutes
                )
                app.repository.markScreenAlert2h30Sent(todayLog.logicalDate)
            } else if (usedMinutes >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES &&
                state.screenAlert2hSentDate != todayLog.logicalDate
            ) {
                NotificationHelper.sendScreenTimeWarning(
                    context = applicationContext,
                    isLimitReached = false,
                    usedMinutes = usedMinutes
                )
                app.repository.markScreenAlert2hSent(todayLog.logicalDate)
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "m6_usage_and_rollover_monitor"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UsageAlertWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
