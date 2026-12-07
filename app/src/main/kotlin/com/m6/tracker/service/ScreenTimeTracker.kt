package com.m6.tracker.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.m6.tracker.domain.LogicalDayClock

/**
 * Computes today's phone screen time from the 4:00 AM logical day start
 * using UsageStatsManager.queryEvents, strictly EXCLUDING M6 itself.
 */
class ScreenTimeTracker(private val context: Context) {

    @Suppress("DEPRECATION")
    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    @Suppress("DEPRECATION")
    fun getTodayScreenTimeMinutes(nowMillis: Long = System.currentTimeMillis()): Int {
        if (!hasUsageAccessPermission()) return 0

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0

        val logicalToday = LogicalDayClock.logicalDateFor(nowMillis)
        val dayStartMillis = LogicalDayClock.logicalDayStartMillis(logicalToday)
        // Look back slightly before 4 AM to detect any app already open across the 4:00 AM boundary.
        val queryStartMillis = dayStartMillis - 2 * 60 * 60 * 1000L

        val events = usageStatsManager.queryEvents(queryStartMillis, nowMillis)
        val event = UsageEvents.Event()

        val activePackages = mutableMapOf<String, Long>()
        var totalForegroundMillis = 0L
        val m6Package = context.packageName

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val ts = event.timeStamp

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (pkg != m6Package) {
                        activePackages[pkg] = maxOf(ts, dayStartMillis)
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val start = activePackages.remove(pkg)
                    if (start != null && pkg != m6Package && ts > dayStartMillis) {
                        val boundedStart = maxOf(start, dayStartMillis)
                        if (ts > boundedStart) {
                            totalForegroundMillis += (ts - boundedStart)
                        }
                    }
                }

                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    if (ts > dayStartMillis && activePackages.isNotEmpty()) {
                        for ((openPkg, start) in activePackages) {
                            if (openPkg != m6Package) {
                                val boundedStart = maxOf(start, dayStartMillis)
                                if (ts > boundedStart) {
                                    totalForegroundMillis += (ts - boundedStart)
                                }
                            }
                        }
                    }
                    activePackages.clear()
                }
            }
        }

        // Include live elapsed time for any still-open non-M6 foreground app up to nowMillis.
        for ((openPkg, start) in activePackages) {
            if (openPkg != m6Package) {
                val boundedStart = maxOf(start, dayStartMillis)
                if (nowMillis > boundedStart) {
                    totalForegroundMillis += (nowMillis - boundedStart)
                }
            }
        }

        return (totalForegroundMillis / 60_000L).toInt().coerceAtLeast(0)
    }
}
