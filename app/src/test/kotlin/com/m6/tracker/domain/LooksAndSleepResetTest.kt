package com.m6.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class LooksAndSleepResetTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `sleep display shows morning sleep before 11am and resets after 11am`() {
        val dec8 = LocalDate.of(2026, 12, 8)
        val wake7Am = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        val morning930Am = ZonedDateTime.of(2026, 12, 8, 9, 30, 0, 0, zone).toInstant().toEpochMilli()
        val at11Am = ZonedDateTime.of(2026, 12, 8, 11, 0, 0, 0, zone).toInstant().toEpochMilli()
        val evening917Pm = ZonedDateTime.of(2026, 12, 8, 21, 17, 0, 0, zone).toInstant().toEpochMilli()
        val lateNight130AmDec9 = ZonedDateTime.of(2026, 12, 9, 1, 30, 0, 0, zone).toInstant().toEpochMilli()

        val sessions = listOf(wake7Am to 366L)

        // Before 11:00 AM -> shows full morning wake-up sleep
        assertFalse(LogicalDayClock.isAfterSleepDisplayReset(morning930Am, dec8, zone))
        assertEquals(
            366L,
            LogicalDayClock.computeSleepDisplayMinutes(dec8, 366L, sessions, morning930Am, zone)
        )

        // At 11:00 AM and later evening -> cleared back to 0h 00m for tonight
        assertTrue(LogicalDayClock.isAfterSleepDisplayReset(at11Am, dec8, zone))
        assertEquals(
            0L,
            LogicalDayClock.computeSleepDisplayMinutes(dec8, 366L, sessions, at11Am, zone)
        )
        assertEquals(
            0L,
            LogicalDayClock.computeSleepDisplayMinutes(dec8, 366L, sessions, evening917Pm, zone)
        )

        // Still same logical day at 01:30 AM next calendar day -> stays reset at 0h 00m
        assertEquals(dec8, LogicalDayClock.logicalDateFor(lateNight130AmDec9, zone))
        assertEquals(
            0L,
            LogicalDayClock.computeSleepDisplayMinutes(dec8, 366L, sessions, lateNight130AmDec9, zone)
        )
    }

    @Test
    fun `sleep logged or adjusted after 11am remains visible on sleep screen`() {
        val dec8 = LocalDate.of(2026, 12, 8)
        val wake7Am = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nap230Pm = ZonedDateTime.of(2026, 12, 8, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
        val evening8Pm = ZonedDateTime.of(2026, 12, 8, 20, 0, 0, 0, zone).toInstant().toEpochMilli()

        val sessions = listOf(
            wake7Am to 366L,
            nap230Pm to 45L
        )

        assertEquals(
            45L,
            LogicalDayClock.computeSleepDisplayMinutes(dec8, 411L, sessions, evening8Pm, zone)
        )
    }

    @Test
    fun `looks maxing schedule assigns mon-wed-fri thumb pulling, tue-thu-sat chin exercises, sun rest, and daily night`() {
        // Dec 7, 2026 is Monday ... Dec 13, 2026 is Sunday
        val mon = LocalDate.of(2026, 12, 7)
        val tue = LocalDate.of(2026, 12, 8)
        val wed = LocalDate.of(2026, 12, 9)
        val thu = LocalDate.of(2026, 12, 10)
        val fri = LocalDate.of(2026, 12, 11)
        val sat = LocalDate.of(2026, 12, 12)
        val sun = LocalDate.of(2026, 12, 13)

        listOf(mon, wed, fri).forEach { date ->
            val alt = LooksMaxingProgram.alternatingExercisesFor(date.dayOfWeek).map { it.title }
            assertEquals(listOf("Thumb Pulling"), alt)
            assertFalse(LooksMaxingProgram.isAlternatingRestDay(date))
            assertEquals(
                listOf("Thumb Pulling", "Eye Pulling", "Lip Up", "Lip Drag"),
                LooksMaxingProgram.dueExercisesFor(date).map { it.title }
            )
        }

        listOf(tue, thu, sat).forEach { date ->
            val alt = LooksMaxingProgram.alternatingExercisesFor(date.dayOfWeek).map { it.title }
            assertEquals(listOf("Chin Tucks", "Chin Holds"), alt)
            assertFalse(LooksMaxingProgram.isAlternatingRestDay(date))
            assertEquals(
                listOf("Chin Tucks", "Chin Holds", "Eye Pulling", "Lip Up", "Lip Drag"),
                LooksMaxingProgram.dueExercisesFor(date).map { it.title }
            )
        }

        assertTrue(LooksMaxingProgram.isAlternatingRestDay(sun))
        assertTrue(LooksMaxingProgram.alternatingExercisesFor(sun.dayOfWeek).isEmpty())
        assertEquals(
            listOf("Eye Pulling", "Lip Up", "Lip Drag"),
            LooksMaxingProgram.dueExercisesFor(sun).map { it.title }
        )
    }
}
