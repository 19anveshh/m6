package com.m6.tracker.domain

import org.junit.Assert.assertEquals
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
    fun `study rollover applies 1_6x then 2_2x and caps at 12 hours`() {
        // Missed 60 mins on Day 1 -> 360 + 60 * 1.6 = 456m, streak = 1
        val miss1 = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 360,
            yesterdayStudiedSeconds = 300L * 60L,
            previousConsecutiveMisses = 0
        )
        assertEquals(456, miss1.nextTargetMinutes)
        assertEquals(96, miss1.penaltyMinutes)
        assertEquals(1, miss1.newConsecutiveMisses)

        // Missed 200 mins on Day 2 -> 360 + 200 * 2.2 = 800 -> capped at 720m, streak = 2
        val miss2 = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 456,
            yesterdayStudiedSeconds = 256L * 60L,
            previousConsecutiveMisses = miss1.newConsecutiveMisses
        )
        assertEquals(720, miss2.nextTargetMinutes)
        assertEquals(360, miss2.penaltyMinutes)
        assertEquals(2, miss2.newConsecutiveMisses)

        // Completing full target resets streak to 0 and target to 360m
        val cleared = RolloverEngine.computeNextStudyTarget(
            yesterdayTargetMinutes = 720,
            yesterdayStudiedSeconds = 720L * 60L,
            previousConsecutiveMisses = 2
        )
        assertEquals(360, cleared.nextTargetMinutes)
        assertEquals(0, cleared.penaltyMinutes)
        assertEquals(0, cleared.newConsecutiveMisses)
    }

    @Test
    fun `earning rollover resets, doubles on zero, carries gap on partial, caps at 1600`() {
        assertEquals(100, RolloverEngine.computeNextEarningTarget(200, 200))
        assertEquals(200, RolloverEngine.computeNextEarningTarget(100, 0))
        assertEquals(400, RolloverEngine.computeNextEarningTarget(200, 0))
        assertEquals(1600, RolloverEngine.computeNextEarningTarget(1000, 0))
        // Partial: earned 60 out of 100 -> 100 + 40 = 140
        assertEquals(140, RolloverEngine.computeNextEarningTarget(100, 60))
        // Partial cap check: target 1600, earned 1 -> 100 + 1599 = 1699 -> capped at 1600
        assertEquals(1600, RolloverEngine.computeNextEarningTarget(1600, 1))
    }
}
