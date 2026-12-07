package com.m6.tracker.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.m6.tracker.M6Application
import com.m6.tracker.data.local.datastore.ActiveTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StudyWalkForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private lateinit var stepCounterManager: StepCounterManager

    private val app: M6Application
        get() = application as M6Application

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        stepCounterManager = StepCounterManager(
            context = this,
            onStepCounterReading = { total ->
                serviceScope.launch { app.repository.updateWalkStepReading(total) }
            },
            onStepDetectedFallback = {
                serviceScope.launch { app.repository.incrementWalkStepFallback() }
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground(
            notification = NotificationHelper.buildTimerNotification(
                context = this,
                title = "M6 Active",
                content = "Syncing local timer..."
            ),
            includeHealth = false
        )

        serviceScope.launch {
            when (intent?.action) {
                ACTION_START_STUDY -> app.repository.startOrResumeStudy()
                ACTION_PAUSE_STUDY -> app.repository.pauseStudy()
                ACTION_START_WALK -> app.repository.startWalk()
                ACTION_STOP_WALK -> app.repository.stopWalk()
                ACTION_SYNC -> app.repository.ensureTodayAndRollover()
            }
            syncSensorsAndTicker()
        }

        return START_STICKY
    }

    private fun startAsForeground(notification: android.app.Notification, includeHealth: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val fgsType = if (includeHealth && stepCounterManager.hasActivityPermission()) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            startForeground(NotificationHelper.ONGOING_NOTIFICATION_ID, notification, fgsType)
        } else {
            startForeground(NotificationHelper.ONGOING_NOTIFICATION_ID, notification)
        }
    }

    private suspend fun syncSensorsAndTicker() {
        val state = app.repository.activeTimerState.first()
        if (state.walkRunning) {
            stepCounterManager.start()
        } else {
            stepCounterManager.stop()
        }

        if (!state.studyRunning && !state.walkRunning) {
            tickerJob?.cancel()
            tickerJob = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        startAsForeground(
            notification = buildNotification(state),
            includeHealth = state.walkRunning
        )

        if (tickerJob?.isActive != true) {
            tickerJob = serviceScope.launch {
                while (isActive) {
                    val latest = app.repository.activeTimerState.first()
                    if (!latest.studyRunning && !latest.walkRunning) {
                        stepCounterManager.stop()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    }
                    if (latest.walkRunning) stepCounterManager.start() else stepCounterManager.stop()
                    updateOngoingNotification(latest)
                    delay(1000L)
                }
            }
        }
    }

    private fun buildNotification(state: ActiveTimerState): android.app.Notification {
        val now = System.currentTimeMillis()
        val parts = mutableListOf<String>()
        if (state.studyRunning && state.studySegmentStartMillis > 0L) {
            val totalStudySeconds = state.studyAccumulatedBeforeSegmentSeconds +
                ((now - state.studySegmentStartMillis) / 1000L).coerceAtLeast(0L)
            parts += "Study ${formatHms(totalStudySeconds)}"
        }
        if (state.walkRunning && state.walkStartMillis > 0L) {
            val walkSeconds = ((now - state.walkStartMillis) / 1000L).coerceAtLeast(0L)
            parts += "Walk ${formatMs(walkSeconds)} · ${state.walkCurrentSessionSteps} steps"
        }

        val title = when {
            state.studyRunning && state.walkRunning -> "M6 Study + Walk Active"
            state.studyRunning -> "M6 Study Timer Running"
            state.walkRunning -> "M6 Walk Session Active"
            else -> "M6"
        }
        val content = parts.joinToString(" | ").ifBlank { "Offline discipline tracker" }
        return NotificationHelper.buildTimerNotification(this, title, content)
    }

    private fun updateOngoingNotification(state: ActiveTimerState) {
        val manager = getSystemService(android.app.NotificationManager::class.java)
        manager?.notify(
            NotificationHelper.ONGOING_NOTIFICATION_ID,
            buildNotification(state)
        )
    }

    private fun formatHms(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return "%02d:%02d:%02d".format(h, m, s)
    }

    private fun formatMs(totalSeconds: Long): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return "%02d:%02d".format(m, s)
    }

    override fun onDestroy() {
        stepCounterManager.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SYNC = "com.m6.tracker.ACTION_SYNC"
        const val ACTION_START_STUDY = "com.m6.tracker.ACTION_START_STUDY"
        const val ACTION_PAUSE_STUDY = "com.m6.tracker.ACTION_PAUSE_STUDY"
        const val ACTION_START_WALK = "com.m6.tracker.ACTION_START_WALK"
        const val ACTION_STOP_WALK = "com.m6.tracker.ACTION_STOP_WALK"

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, StudyWalkForegroundService::class.java).apply {
                this.action = action
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
