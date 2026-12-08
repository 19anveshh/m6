package com.m6.tracker.domain

import com.m6.tracker.data.local.db.DailyLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RolloverAndClockTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `logicalDateFor uses 4am cutoff`() {
        val before4am = ZonedDateTime.of(2026, 12, 8, 3, 59, 0, 0, zone).toInstant().toEpochMilli()
        val at4am = ZonedDateTime.of(2026, 12, 8, 4, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(LocalDate.of(2026, 12, 7), LogicalDayClock.logicalDateFor(before4am, zone))
        assertEquals(LocalDate.of(2026, 12, 8), LogicalDayClock.logicalDateFor(at4am, zone))
    }

    @Test
    fun `splitAcrossLogicalDays splits segment crossing 4am`() {
        val start = ZonedDateTime.of(2026, 12, 8, 3, 45, 0, 0, zone).toInstant().toEpochMilli()
        val end = ZonedDateTime.of(2026, 12, 8, 4, 15, 0, 0, zone).toInstant().toEpochMilli()

        val slices = LogicalDayClock.splitAcrossLogicalDays(start, end, zone)
        assertEquals(2, slices.size)
        assertEquals("2026-12-07", slices[0].logicalDate)
        assertEquals(900L, slices[0].durationSeconds)
        assertEquals("2026-12-08", slices[1].logicalDate)
        assertEquals(900L, slices[1].durationSeconds)
    }

    @Test
    fun `study rollover applies 1_6x then 2_2x from 2h base and caps at 12 hours`() {
        // Base = 120m (2h). Studied 60m -> R = 60m -> 120 + 60 * 1.6 = 216m (96m penalty)
        val miss1 = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 120,
            yesterdayStudiedSeconds = 60L * 60L,
            previousConsecutiveMisses = 0
        )
        assertEquals(216, miss1.nextTargetMinutes)
        assertEquals(96, miss1.penaltyMinutes)
        assertEquals(1, miss1.newConsecutiveMisses)

        // Day 2: studied 0m of 216m -> R = 216m -> 120 + 216 * 2.2 = 595m (475m penalty)
        val miss2 = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 216,
            yesterdayStudiedSeconds = 0L,
            previousConsecutiveMisses = miss1.newConsecutiveMisses
        )
        assertEquals(595, miss2.nextTargetMinutes)
        assertEquals(475, miss2.penaltyMinutes)
        assertEquals(2, miss2.newConsecutiveMisses)

        // Day 3 miss -> capped at 720m (12h)
        val miss3 = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 595,
            yesterdayStudiedSeconds = 0L,
            previousConsecutiveMisses = miss2.newConsecutiveMisses
        )
        assertEquals(720, miss3.nextTargetMinutes)
        assertEquals(600, miss3.penaltyMinutes)
        assertEquals(3, miss3.newConsecutiveMisses)

        val cleared = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 720,
            yesterdayStudiedSeconds = 720L * 60L,
            previousConsecutiveMisses = 3
        )
        assertEquals(120, cleared.nextTargetMinutes)
        assertEquals(0, cleared.penaltyMinutes)
        assertEquals(0, cleared.newConsecutiveMisses)
    }

    @Test
    fun `screen time limit is 3h and sleep minimum is 6h`() {
        assertEquals(100, RolloverEngine.BASE_EARNING_INR)
        assertEquals(120, RolloverEngine.BASE_STUDY_MINUTES)
        assertEquals(180, RolloverEngine.SCREEN_TIME_LIMIT_MINUTES)
        assertEquals(150, RolloverEngine.SCREEN_TIME_WARNING_MINUTES)
        assertEquals(360, RolloverEngine.SLEEP_TARGET_MINUTES)

        assertFalse(DailyLogEntity(logicalDate = "2026-12-08", dayNumber = 1, sleepDurationMinutes = 359L).isSleepLogged)
        assertTrue(DailyLogEntity(logicalDate = "2026-12-08", dayNumber = 1, sleepDurationMinutes = 360L).isSleepLogged)
        assertTrue(DailyLogEntity(logicalDate = "2026-12-08", dayNumber = 1, screenTimeMinutes = 180).isScreenTimeUnderLimit)
        assertFalse(DailyLogEntity(logicalDate = "2026-12-08", dayNumber = 1, screenTimeMinutes = 181).isScreenTimeUnderLimit)
    }

    @Test
    fun `earning rollover resets, doubles on zero, carries gap on partial, caps at 1600`() {
        assertEquals(100, RolloverEngine.computeNextEarningTarget(200, 200))
        assertEquals(200, RolloverEngine.computeNextEarningTarget(100, 0))
        assertEquals(400, RolloverEngine.computeNextEarningTarget(200, 0))
        assertEquals(1600, RolloverEngine.computeNextEarningTarget(1000, 0))
        assertEquals(140, RolloverEngine.computeNextEarningTarget(100, 60))
        assertEquals(1600, RolloverEngine.computeNextEarningTarget(1600, 1))
    }

    @Test
    fun `multi-day catch-up rollover compounds missed days accurately and is idempotent`() {
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)
        val day3 = LocalDate.of(2026, 12, 3)
        val day4 = LocalDate.of(2026, 12, 4)

        // Day 1: studied 60m of 120m (R = 60m), earned ₹0 of ₹100
        val seed = mapOf(
            day1 to RolloverEngine.RolloverDayRecord(
                logicalDate = day1,
                studyTargetMinutes = 120,
                studyCompletedSeconds = 60L * 60L,
                earningTargetInr = 100,
                earningLoggedInr = 0
            )
        )

        // App reopens on Day 4 (Days 2 & 3 had zero activity while phone was off)
        val firstRun = RolloverEngine.runCatchUpRollover(
            existingRecords = seed,
            lastEvaluatedDate = day1,
            currentLogicalDate = day4,
            initialConsecutiveMisses = 0
        )

        // Day 2: 120 + 60 * 1.6 = 216m, ₹200
        val recDay2 = firstRun.updatedRecords.getValue(day2)
        assertEquals(216, recDay2.studyTargetMinutes)
        assertEquals(200, recDay2.earningTargetInr)
        assertTrue(recDay2.isRolledOver)

        // Day 3: Day 2 missed completely -> 120 + 216 * 2.2 = 595m, ₹400
        val recDay3 = firstRun.updatedRecords.getValue(day3)
        assertEquals(595, recDay3.studyTargetMinutes)
        assertEquals(400, recDay3.earningTargetInr)
        assertTrue(recDay3.isRolledOver)

        // Day 4: Day 3 missed completely -> 120 + 595 * 2.2 = 1429 -> capped 720m, ₹800, streak = 3
        val recDay4 = firstRun.updatedRecords.getValue(day4)
        assertEquals(720, recDay4.studyTargetMinutes)
        assertEquals(800, recDay4.earningTargetInr)
        assertEquals(3, firstRun.consecutiveStudyMisses)

        // Running catch-up a second time (even if called again from day1 or day4) must be idempotent
        val secondRun = RolloverEngine.runCatchUpRollover(
            existingRecords = firstRun.updatedRecords,
            lastEvaluatedDate = day1,
            currentLogicalDate = day4,
            initialConsecutiveMisses = 0
        )
        assertEquals(firstRun.updatedRecords, secondRun.updatedRecords)
        assertEquals(3, secondRun.consecutiveStudyMisses)
    }
}
