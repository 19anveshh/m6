package com.m6.tracker.domain

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure rollover math and idempotent multi-day catch-up engine for Study & Earning targets
 * evaluated at each 4:00 AM logical day boundary.
 */
object RolloverEngine {
    const val BASE_STUDY_MINUTES = 120
    const val MAX_STUDY_MINUTES = 720
    const val FIRST_MISS_MULTIPLIER = 1.6
    const val REPEAT_MISS_MULTIPLIER = 2.2

    const val BASE_EARNING_INR = 100
    const val MAX_EARNING_INR = 1600

    const val WALK_TARGET_MINUTES = 30
    const val SCREEN_TIME_LIMIT_MINUTES = 180
    const val SCREEN_TIME_WARNING_MINUTES = 150
    const val SLEEP_TARGET_MINUTES = 360

    data class StudyRolloverResult(
        val nextTargetMinutes: Int,
        val penaltyMinutes: Int,
        val newConsecutiveMisses: Int
    )

    data class RolloverDayRecord(
        val logicalDate: LocalDate,
        val studyTargetMinutes: Int = BASE_STUDY_MINUTES,
        val studyPenaltyMinutes: Int = 0,
        val studyCompletedSeconds: Long = 0L,
        val consecutiveMissesAtEnd: Int = 0,
        val earningTargetInr: Int = BASE_EARNING_INR,
        val earningLoggedInr: Int = 0,
        val isRolledOver: Boolean = false
    )

    data class CatchUpResult(
        val updatedRecords: Map<LocalDate, RolloverDayRecord>,
        val lastEvaluatedDate: LocalDate,
        val consecutiveStudyMisses: Int
    )

    fun computeNextStudyTarget(
        yesterdayTargetMinutes: Int,
        yesterdayStudiedSeconds: Long,
        previousConsecutiveMisses: Int
    ): StudyRolloverResult {
        val studiedMinutes = (yesterdayStudiedSeconds / 60L).toInt()
        val remainingMinutes = max(0, yesterdayTargetMinutes - studiedMinutes)

        if (remainingMinutes == 0) {
            return StudyRolloverResult(
                nextTargetMinutes = BASE_STUDY_MINUTES,
                penaltyMinutes = 0,
                newConsecutiveMisses = 0
            )
        }

        val newConsecutiveMisses = previousConsecutiveMisses + 1
        val multiplier = if (newConsecutiveMisses == 1) FIRST_MISS_MULTIPLIER else REPEAT_MISS_MULTIPLIER
        val rawTarget = BASE_STUDY_MINUTES + (remainingMinutes * multiplier).roundToInt()
        val cappedTarget = min(MAX_STUDY_MINUTES, rawTarget)

        return StudyRolloverResult(
            nextTargetMinutes = cappedTarget,
            penaltyMinutes = max(0, cappedTarget - BASE_STUDY_MINUTES),
            newConsecutiveMisses = newConsecutiveMisses
        )
    }

    fun computeNextEarningTarget(
        yesterdayTargetInr: Int,
        yesterdayEarnedInr: Int
    ): Int {
        if (yesterdayEarnedInr >= yesterdayTargetInr) {
            return BASE_EARNING_INR
        }
        if (yesterdayEarnedInr <= 0) {
            return min(MAX_EARNING_INR, yesterdayTargetInr * 2)
        }
        val gap = yesterdayTargetInr - yesterdayEarnedInr
        return min(MAX_EARNING_INR, BASE_EARNING_INR + gap)
    }

    /**
     * Pure, idempotent catch-up rollover from [lastEvaluatedDate] through [currentLogicalDate].
     * Safe to invoke multiple times for the same day or after multi-day offline gaps.
     */
    fun runCatchUpRollover(
        existingRecords: Map<LocalDate, RolloverDayRecord>,
        lastEvaluatedDate: LocalDate,
        currentLogicalDate: LocalDate,
        initialConsecutiveMisses: Int
    ): CatchUpResult {
        val records = existingRecords.toMutableMap()
        var consecutiveMisses = initialConsecutiveMisses

        if (!lastEvaluatedDate.isBefore(currentLogicalDate)) {
            if (!records.containsKey(currentLogicalDate)) {
                records[currentLogicalDate] = RolloverDayRecord(logicalDate = currentLogicalDate)
            }
            return CatchUpResult(
                updatedRecords = records,
                lastEvaluatedDate = currentLogicalDate,
                consecutiveStudyMisses = consecutiveMisses
            )
        }

        var cursor = lastEvaluatedDate
        while (cursor.isBefore(currentLogicalDate)) {
            val current = records[cursor] ?: RolloverDayRecord(logicalDate = cursor)
            val nextDate = cursor.plusDays(1)

            if (!current.isRolledOver) {
                val studyRollover = computeNextStudyTarget(
                    yesterdayTargetMinutes = current.studyTargetMinutes,
                    yesterdayStudiedSeconds = current.studyCompletedSeconds,
                    previousConsecutiveMisses = consecutiveMisses
                )
                val nextEarningTarget = computeNextEarningTarget(
                    yesterdayTargetInr = current.earningTargetInr,
                    yesterdayEarnedInr = current.earningLoggedInr
                )
                consecutiveMisses = studyRollover.newConsecutiveMisses

                records[cursor] = current.copy(
                    isRolledOver = true,
                    consecutiveMissesAtEnd = consecutiveMisses
                )

                val existingNext = records[nextDate]
                if (existingNext == null) {
                    records[nextDate] = RolloverDayRecord(
                        logicalDate = nextDate,
                        studyTargetMinutes = studyRollover.nextTargetMinutes,
                        studyPenaltyMinutes = studyRollover.penaltyMinutes,
                        earningTargetInr = nextEarningTarget
                    )
                } else if (!existingNext.isRolledOver) {
                    records[nextDate] = existingNext.copy(
                        studyTargetMinutes = studyRollover.nextTargetMinutes,
                        studyPenaltyMinutes = studyRollover.penaltyMinutes,
                        earningTargetInr = nextEarningTarget
                    )
                }
            } else {
                consecutiveMisses = current.consecutiveMissesAtEnd
            }

            cursor = nextDate
        }

        if (!records.containsKey(currentLogicalDate)) {
            records[currentLogicalDate] = RolloverDayRecord(logicalDate = currentLogicalDate)
        }

        return CatchUpResult(
            updatedRecords = records,
            lastEvaluatedDate = currentLogicalDate,
            consecutiveStudyMisses = consecutiveMisses
        )
    }
}
