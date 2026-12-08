package com.m6.tracker.data.local.db

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Immutable
@Serializable
@Entity(tableName = "checklist_templates")
data class ChecklistTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
@Entity(
    tableName = "daily_ticks",
    primaryKeys = ["logicalDate", "tickKey"],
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
data class DailyTickEntity(
    val logicalDate: String,
    val tickKey: String,
    val completed: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
