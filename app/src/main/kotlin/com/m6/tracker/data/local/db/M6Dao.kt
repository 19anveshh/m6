package com.m6.tracker.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface M6Dao {

    @Query("SELECT * FROM daily_logs WHERE logicalDate = :date")
    fun observeDailyLog(date: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE logicalDate = :date")
    suspend fun getDailyLog(date: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY logicalDate DESC")
    fun observeAllDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY logicalDate ASC")
    suspend fun getAllDailyLogsAsc(): List<DailyLogEntity>

    @Upsert
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Upsert
    suspend fun upsertDailyLogs(logs: List<DailyLogEntity>)

    // Study sessions
    @Insert
    suspend fun insertStudySession(session: StudySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySessions(sessions: List<StudySessionEntity>)

    @Query("SELECT * FROM study_sessions ORDER BY startTimeMillis ASC")
    suspend fun getAllStudySessions(): List<StudySessionEntity>

    @Query("SELECT * FROM study_sessions WHERE logicalDate = :date ORDER BY startTimeMillis DESC")
    fun observeStudySessionsForDate(date: String): Flow<List<StudySessionEntity>>

    // Walk sessions
    @Insert
    suspend fun insertWalkSession(session: WalkSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalkSessions(sessions: List<WalkSessionEntity>)

    @Query("SELECT * FROM walk_sessions ORDER BY startTimeMillis ASC")
    suspend fun getAllWalkSessions(): List<WalkSessionEntity>

    @Query("SELECT * FROM walk_sessions WHERE logicalDate = :date ORDER BY startTimeMillis DESC")
    fun observeWalkSessionsForDate(date: String): Flow<List<WalkSessionEntity>>

    // Earning entries
    @Insert
    suspend fun insertEarningEntry(entry: EarningEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEarningEntries(entries: List<EarningEntryEntity>)

    @Query("SELECT * FROM earning_entries ORDER BY timestampMillis ASC")
    suspend fun getAllEarningEntries(): List<EarningEntryEntity>

    @Query("SELECT * FROM earning_entries WHERE logicalDate = :date ORDER BY timestampMillis DESC")
    fun observeEarningEntriesForDate(date: String): Flow<List<EarningEntryEntity>>

    // Sleep sessions
    @Insert
    suspend fun insertSleepSession(session: SleepSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepSessions(sessions: List<SleepSessionEntity>)

    @Query("SELECT * FROM sleep_sessions ORDER BY wakeTimeMillis ASC")
    suspend fun getAllSleepSessions(): List<SleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE logicalDate = :date ORDER BY wakeTimeMillis DESC")
    fun observeSleepSessionsForDate(date: String): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE logicalDate = :date ORDER BY wakeTimeMillis ASC")
    suspend fun getSleepSessionsForDate(date: String): List<SleepSessionEntity>

    // Custom Checklist Templates & Daily Tick Boxes
    @Query("SELECT * FROM checklist_templates WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveChecklistTemplates(): Flow<List<ChecklistTemplateEntity>>

    @Query("SELECT * FROM checklist_templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllChecklistTemplates(): List<ChecklistTemplateEntity>

    @Query("SELECT MAX(sortOrder) FROM checklist_templates")
    suspend fun getMaxChecklistSortOrder(): Int?

    @Insert
    suspend fun insertChecklistTemplate(template: ChecklistTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistTemplates(templates: List<ChecklistTemplateEntity>)

    @Query("UPDATE checklist_templates SET isArchived = 1 WHERE id = :id")
    suspend fun archiveChecklistTemplate(id: Long)

    @Query("SELECT * FROM daily_ticks WHERE logicalDate = :date")
    fun observeDailyTicksForDate(date: String): Flow<List<DailyTickEntity>>

    @Query("SELECT * FROM daily_ticks WHERE logicalDate = :date AND tickKey = :tickKey LIMIT 1")
    suspend fun getDailyTick(date: String, tickKey: String): DailyTickEntity?

    @Query("SELECT * FROM daily_ticks ORDER BY logicalDate ASC, tickKey ASC")
    suspend fun getAllDailyTicks(): List<DailyTickEntity>

    @Upsert
    suspend fun upsertDailyTick(tick: DailyTickEntity)

    @Upsert
    suspend fun upsertDailyTicks(ticks: List<DailyTickEntity>)

    @Query("DELETE FROM daily_ticks")
    suspend fun clearDailyTicks()

    @Query("DELETE FROM checklist_templates")
    suspend fun clearChecklistTemplates()

    @Query("DELETE FROM study_sessions")
    suspend fun clearStudySessions()

    @Query("DELETE FROM walk_sessions")
    suspend fun clearWalkSessions()

    @Query("DELETE FROM earning_entries")
    suspend fun clearEarningEntries()

    @Query("DELETE FROM sleep_sessions")
    suspend fun clearSleepSessions()

    @Query("DELETE FROM daily_logs")
    suspend fun clearDailyLogs()

    @Transaction
    suspend fun replaceAllData(
        dailyLogs: List<DailyLogEntity>,
        studySessions: List<StudySessionEntity>,
        walkSessions: List<WalkSessionEntity>,
        earningEntries: List<EarningEntryEntity>,
        sleepSessions: List<SleepSessionEntity>,
        checklistTemplates: List<ChecklistTemplateEntity> = emptyList(),
        dailyTicks: List<DailyTickEntity> = emptyList()
    ) {
        clearDailyTicks()
        clearChecklistTemplates()
        clearStudySessions()
        clearWalkSessions()
        clearEarningEntries()
        clearSleepSessions()
        clearDailyLogs()

        upsertDailyLogs(dailyLogs)
        insertStudySessions(studySessions)
        insertWalkSessions(walkSessions)
        insertEarningEntries(earningEntries)
        insertSleepSessions(sleepSessions)
        if (checklistTemplates.isNotEmpty()) {
            insertChecklistTemplates(checklistTemplates)
        }
        if (dailyTicks.isNotEmpty()) {
            upsertDailyTicks(dailyTicks)
        }
    }
}
