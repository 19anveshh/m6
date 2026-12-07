package com.m6.tracker.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.m6.tracker.M6Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as M6Application
        CoroutineScope(Dispatchers.Default).launch {
            try {
                app.repository.ensureTodayAndRollover()
                val state = app.repository.activeTimerState.first()
                if (state.studyRunning || state.walkRunning) {
                    StudyWalkForegroundService.sendAction(
                        context,
                        StudyWalkForegroundService.ACTION_SYNC
                    )
                }
                UsageAlertWorker.schedule(context)
                RolloverWorker.scheduleNext4Am(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
