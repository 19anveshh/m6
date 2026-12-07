package com.m6.tracker.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure rollover math for Study and Earning targets at each 4:00 AM day closure.
 */
object RolloverEngine {
    const val BASE_STUDY_MINUTES = 360
    const val MAX_STUDY_MINUTES = 720
    const val FIRST_MISS_MULTIPLIER = 1.6
    const val REPEAT_MISS_MULTIPLIER = 2.2

    const val BASE_EARNING_INR = 100
    const val MAX_EARNING_INR = 1600

    const val WALK_TARGET_MINUTES = 30
    const val SCREEN_TIME_LIMIT_MINUTES = 150
    const val SCREEN_TIME_WARNING_MINUTES = 120

    data class StudyRolloverResult(
        val nextTargetMinutes: Int,
        val penaltyMinutes: Int,
        val newConsecutiveMisses: Int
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
}
