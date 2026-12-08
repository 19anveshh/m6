package com.m6.tracker.domain

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate

enum class LooksSlot {
    ALTERNATING_DAY,
    DAILY_NIGHT
}

@Immutable
data class LooksExercise(
    val id: String,
    val tickKey: String,
    val title: String,
    val scheduleLabel: String,
    val slot: LooksSlot,
    val activeDays: Set<DayOfWeek>
) {
    fun isScheduledOn(dayOfWeek: DayOfWeek): Boolean = dayOfWeek in activeDays
}

/**
 * Pure weekly schedule for the Looks Maxing section:
 * - Mon / Wed / Fri: Thumb Pulling (alternate days)
 * - Tue / Thu / Sat: Chin Tucks & Chin Holds (remaining days, Sunday = Rest)
 * - Every night (all 7 days): Eye Pulling, Lip Up, Lip Drag
 */
object LooksMaxingProgram {
    const val LOOKS_TICK_PREFIX = "looks:"
    const val CUSTOM_TICK_PREFIX = "task:"

    private val monWedFri = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    private val tueThuSat = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
    private val everyDay = DayOfWeek.entries.toSet()

    val alternatingExercises: List<LooksExercise> = listOf(
        LooksExercise(
            id = "thumb_pulling",
            tickKey = "${LOOKS_TICK_PREFIX}thumb_pulling",
            title = "Thumb Pulling",
            scheduleLabel = "Mon • Wed • Fri (Alternate days)",
            slot = LooksSlot.ALTERNATING_DAY,
            activeDays = monWedFri
        ),
        LooksExercise(
            id = "chin_tucks",
            tickKey = "${LOOKS_TICK_PREFIX}chin_tucks",
            title = "Chin Tucks",
            scheduleLabel = "Tue • Thu • Sat (Sun Rest)",
            slot = LooksSlot.ALTERNATING_DAY,
            activeDays = tueThuSat
        ),
        LooksExercise(
            id = "chin_holds",
            tickKey = "${LOOKS_TICK_PREFIX}chin_holds",
            title = "Chin Holds",
            scheduleLabel = "Tue • Thu • Sat (Sun Rest)",
            slot = LooksSlot.ALTERNATING_DAY,
            activeDays = tueThuSat
        )
    )

    val dailyNightExercises: List<LooksExercise> = listOf(
        LooksExercise(
            id = "eye_pulling",
            tickKey = "${LOOKS_TICK_PREFIX}eye_pulling",
            title = "Eye Pulling",
            scheduleLabel = "Daily • Night routine",
            slot = LooksSlot.DAILY_NIGHT,
            activeDays = everyDay
        ),
        LooksExercise(
            id = "lip_up",
            tickKey = "${LOOKS_TICK_PREFIX}lip_up",
            title = "Lip Up",
            scheduleLabel = "Daily • Night routine",
            slot = LooksSlot.DAILY_NIGHT,
            activeDays = everyDay
        ),
        LooksExercise(
            id = "lip_drag",
            tickKey = "${LOOKS_TICK_PREFIX}lip_drag",
            title = "Lip Drag",
            scheduleLabel = "Daily • Night routine",
            slot = LooksSlot.DAILY_NIGHT,
            activeDays = everyDay
        )
    )

    val allExercises: List<LooksExercise> = alternatingExercises + dailyNightExercises

    fun customTickKey(templateId: Long): String = "$CUSTOM_TICK_PREFIX$templateId"

    fun alternatingExercisesFor(dayOfWeek: DayOfWeek): List<LooksExercise> =
        alternatingExercises.filter { it.isScheduledOn(dayOfWeek) }

    fun dueExercisesFor(logicalDate: LocalDate): List<LooksExercise> =
        alternatingExercisesFor(logicalDate.dayOfWeek) + dailyNightExercises

    fun isAlternatingRestDay(logicalDate: LocalDate): Boolean =
        logicalDate.dayOfWeek == DayOfWeek.SUNDAY
}
