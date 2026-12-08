package com.m6.tracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Defines M6's 4:00 AM logical day boundary.
 * Any timestamp between 04:00:00 and 03:59:59 the next morning belongs to the same logical day.
 */
object LogicalDayClock {
    const val DAY_RESET_HOUR = 4L
    const val SLEEP_DISPLAY_RESET_HOUR = 11
    const val TOTAL_PROGRAM_DAYS = 180

    fun logicalDateFor(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDate {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .minusHours(DAY_RESET_HOUR)
            .toLocalDate()
    }

    fun logicalDateStringFor(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = logicalDateFor(epochMillis, zoneId).toString()

    fun logicalDayStartMillis(
        logicalDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return logicalDate.atTime(DAY_RESET_HOUR.toInt(), 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun nextDayStartMillis(
        logicalDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = logicalDayStartMillis(logicalDate.plusDays(1), zoneId)

    fun sleepDisplayResetMillis(
        logicalDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return logicalDate.atTime(SLEEP_DISPLAY_RESET_HOUR, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun isAfterSleepDisplayReset(
        nowMillis: Long,
        logicalDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean = nowMillis >= sleepDisplayResetMillis(logicalDate, zoneId)

    /**
     * Active Sleep screen resets at 11:00 AM back to 0h 00m for tonight while keeping morning
     * sleep safely preserved in DailyLogEntity / 180-Day History. Any sleep logged/adjusted
     * at or after 11:00 AM remains visible for the active cycle.
     */
    fun computeSleepDisplayMinutes(
        logicalDate: LocalDate,
        totalSleepMinutesToday: Long,
        sessionWakeAndDurations: List<Pair<Long, Long>>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val resetMillis = sleepDisplayResetMillis(logicalDate, zoneId)
        if (nowMillis < resetMillis) {
            return totalSleepMinutesToday.coerceAtLeast(0L)
        }
        return sessionWakeAndDurations
            .filter { (wakeMillis, _) -> wakeMillis >= resetMillis }
            .sumOf { (_, durationMinutes) -> durationMinutes }
            .coerceAtLeast(0L)
    }

    fun dayNumberFor(programStartDate: LocalDate, logicalDate: LocalDate): Int {
        val diff = ChronoUnit.DAYS.between(programStartDate, logicalDate).toInt() + 1
        return diff.coerceAtLeast(1)
    }

    /**
     * Splits a [startMillis, endMillis] interval at every 4:00 AM boundary so study time
     * crossing 4:00 AM credits each logical day accurately.
     */
    fun splitAcrossLogicalDays(
        startMillis: Long,
        endMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DayTimeSlice> {
        if (endMillis <= startMillis) return emptyList()
        val slices = mutableListOf<DayTimeSlice>()
        var cursor = startMillis
        while (cursor < endMillis) {
            val day = logicalDateFor(cursor, zoneId)
            val boundary = nextDayStartMillis(day, zoneId)
            val sliceEnd = minOf(endMillis, boundary)
            slices += DayTimeSlice(
                logicalDate = day.toString(),
                startMillis = cursor,
                endMillis = sliceEnd,
                durationSeconds = ((sliceEnd - cursor) / 1000L).coerceAtLeast(0L)
            )
            cursor = sliceEnd
        }
        return slices
    }
}

data class DayTimeSlice(
    val logicalDate: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationSeconds: Long
)
