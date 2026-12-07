package com.m6.tracker.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["logicalDate"],
            childColumns = ["logicalDate"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("logicalDate")]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val logicalDate: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long
)

@Serializable
@Entity(
    tableName = "walk_sessions",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["logicalDate"],
            childColumns = ["logicalDate"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("logicalDate")]
)
data class WalkSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val logicalDate: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val steps: Int
)

@Serializable
@Entity(
    tableName = "earning_entries",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["logicalDate"],
            childColumns = ["logicalDate"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("logicalDate")]
)
data class EarningEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val logicalDate: String,
    val amountInr: Int,
    val note: String = "",
    val timestampMillis: Long
)

@Serializable
@Entity(
    tableName = "sleep_sessions",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["logicalDate"],
            childColumns = ["logicalDate"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("logicalDate")]
)
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val logicalDate: String,
    val sleepStartMillis: Long,
    val wakeTimeMillis: Long,
    val durationMinutes: Long
)
