package com.m6.tracker.data.local.db

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.m6.tracker.domain.RolloverEngine
import kotlinx.serialization.Serializable

@Immutable
@Serializable
@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val logicalDate: String,
    val dayNumber: Int,
    val studyTargetMinutes: Int = RolloverEngine.BASE_STUDY_MINUTES,
    val studyPenaltyMinutes: Int = 0,
    val studyCompletedSeconds: Long = 0L,
    val consecutiveMissesAtEnd: Int = 0,
    val walkDurationSeconds: Long = 0L,
    val walkSteps: Int = 0,
    val earningTargetInr: Int = RolloverEngine.BASE_EARNING_INR,
    val earningLoggedInr: Int = 0,
    val screenTimeMinutes: Int = 0,
    val sleepDurationMinutes: Long = 0L,
    val isRolledOver: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isStudyComplete: Boolean
        get() = studyCompletedSeconds >= studyTargetMinutes * 60L

    val isWalkComplete: Boolean
        get() = walkDurationSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L

    val isScreenTimeUnderLimit: Boolean
        get() = screenTimeMinutes <= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES

    val isEarningComplete: Boolean
        get() = earningLoggedInr >= earningTargetInr

    val isSleepLogged: Boolean
        get() = sleepDurationMinutes >= RolloverEngine.SLEEP_TARGET_MINUTES.toLong()

    fun completedPillarsCount(): Int {
        var count = 0
        if (isStudyComplete) count++
        if (isWalkComplete) count++
        if (isScreenTimeUnderLimit) count++
        if (isEarningComplete) count++
        if (isSleepLogged) count++
        return count
    }
}
