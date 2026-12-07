package com.m6.tracker.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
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
        sleepSessions: List<SleepSessionEntity>
    ) {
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
    }
}
