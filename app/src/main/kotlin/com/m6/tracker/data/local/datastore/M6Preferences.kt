package com.m6.tracker.data.local.datastore

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.m6DataStore: DataStore<Preferences> by preferencesDataStore(name = "m6_prefs")

@Immutable
data class ActiveTimerState(
    val programStartDate: String = "",
    val lastEvaluatedLogicalDate: String = "",
    val consecutiveStudyMisses: Int = 0,
    val studyRunning: Boolean = false,
    val studySegmentStartMillis: Long = 0L,
    val studyActiveLogicalDate: String = "",
    val studyAccumulatedBeforeSegmentSeconds: Long = 0L,
    val walkRunning: Boolean = false,
    val walkStartMillis: Long = 0L,
    val walkLogicalDate: String = "",
    val walkInitialSensorSteps: Int = -1,
    val walkAccumulatedBeforeResetSteps: Int = 0,
    val walkCurrentSessionSteps: Int = 0,
    val sleepRunning: Boolean = false,
    val sleepStartMillis: Long = 0L,
    val screenAlert2hSentDate: String = "",
    val screenAlert2h30SentDate: String = "",
    val screenTimeOffsetDate: String = "",
    val screenTimeOffsetMinutes: Int = 0,
    val reduceMotionOverride: Boolean = false,
    val targetsRecalibratedV3: Boolean = false
)

class M6Preferences(private val context: Context) {

    object Keys {
        val PROGRAM_START_DATE = stringPreferencesKey("program_start_date")
        val LAST_EVALUATED_LOGICAL_DATE = stringPreferencesKey("last_evaluated_logical_date")
        val CONSECUTIVE_STUDY_MISSES = intPreferencesKey("consecutive_study_misses")

        val STUDY_TIMER_RUNNING = booleanPreferencesKey("study_timer_running")
        val STUDY_ACTIVE_SEGMENT_START_MILLIS = longPreferencesKey("study_active_segment_start_millis")
        val STUDY_ACTIVE_LOGICAL_DATE = stringPreferencesKey("study_active_logical_date")
        val STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT = longPreferencesKey("study_accumulated_seconds_before_segment")

        val WALK_TIMER_RUNNING = booleanPreferencesKey("walk_timer_running")
        val WALK_START_MILLIS = longPreferencesKey("walk_start_millis")
        val WALK_LOGICAL_DATE = stringPreferencesKey("walk_logical_date")
        val WALK_INITIAL_SENSOR_STEPS = intPreferencesKey("walk_initial_sensor_steps")
        val WALK_ACCUMULATED_BEFORE_RESET_STEPS = intPreferencesKey("walk_accumulated_before_reset_steps")
        val WALK_CURRENT_SESSION_STEPS = intPreferencesKey("walk_current_session_steps")

        val SLEEP_TIMER_RUNNING = booleanPreferencesKey("sleep_timer_running")
        val SLEEP_START_MILLIS = longPreferencesKey("sleep_start_millis")

        val SCREEN_ALERT_2H_SENT_DATE = stringPreferencesKey("screen_alert_2h_sent_date")
        val SCREEN_ALERT_2H30_SENT_DATE = stringPreferencesKey("screen_alert_2h30_sent_date")
        val SCREEN_TIME_OFFSET_DATE = stringPreferencesKey("screen_time_offset_date")
        val SCREEN_TIME_OFFSET_MINUTES = intPreferencesKey("screen_time_offset_minutes")
        val REDUCE_MOTION_OVERRIDE = booleanPreferencesKey("reduce_motion_override")
        val TARGETS_RECALIBRATED_V3 = booleanPreferencesKey("targets_recalibrated_v3")
    }

    val stateFlow: Flow<ActiveTimerState> = context.m6DataStore.data.map { prefs ->
        ActiveTimerState(
            programStartDate = prefs[Keys.PROGRAM_START_DATE] ?: "",
            lastEvaluatedLogicalDate = prefs[Keys.LAST_EVALUATED_LOGICAL_DATE] ?: "",
            consecutiveStudyMisses = prefs[Keys.CONSECUTIVE_STUDY_MISSES] ?: 0,
            studyRunning = prefs[Keys.STUDY_TIMER_RUNNING] ?: false,
            studySegmentStartMillis = prefs[Keys.STUDY_ACTIVE_SEGMENT_START_MILLIS] ?: 0L,
            studyActiveLogicalDate = prefs[Keys.STUDY_ACTIVE_LOGICAL_DATE] ?: "",
            studyAccumulatedBeforeSegmentSeconds = prefs[Keys.STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT] ?: 0L,
            walkRunning = prefs[Keys.WALK_TIMER_RUNNING] ?: false,
            walkStartMillis = prefs[Keys.WALK_START_MILLIS] ?: 0L,
            walkLogicalDate = prefs[Keys.WALK_LOGICAL_DATE] ?: "",
            walkInitialSensorSteps = prefs[Keys.WALK_INITIAL_SENSOR_STEPS] ?: -1,
            walkAccumulatedBeforeResetSteps = prefs[Keys.WALK_ACCUMULATED_BEFORE_RESET_STEPS] ?: 0,
            walkCurrentSessionSteps = prefs[Keys.WALK_CURRENT_SESSION_STEPS] ?: 0,
            sleepRunning = prefs[Keys.SLEEP_TIMER_RUNNING] ?: false,
            sleepStartMillis = prefs[Keys.SLEEP_START_MILLIS] ?: 0L,
            screenAlert2hSentDate = prefs[Keys.SCREEN_ALERT_2H_SENT_DATE] ?: "",
            screenAlert2h30SentDate = prefs[Keys.SCREEN_ALERT_2H30_SENT_DATE] ?: "",
            screenTimeOffsetDate = prefs[Keys.SCREEN_TIME_OFFSET_DATE] ?: "",
            screenTimeOffsetMinutes = prefs[Keys.SCREEN_TIME_OFFSET_MINUTES] ?: 0,
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION_OVERRIDE] ?: false,
            targetsRecalibratedV3 = prefs[Keys.TARGETS_RECALIBRATED_V3] ?: false
        )
    }

    suspend fun getSnapshot(): ActiveTimerState = stateFlow.first()

    suspend fun ensureInitialized(todayLogicalDate: String) {
        context.m6DataStore.edit { prefs ->
            if (prefs[Keys.PROGRAM_START_DATE].isNullOrBlank()) {
                prefs[Keys.PROGRAM_START_DATE] = todayLogicalDate
            }
            if (prefs[Keys.LAST_EVALUATED_LOGICAL_DATE].isNullOrBlank()) {
                prefs[Keys.LAST_EVALUATED_LOGICAL_DATE] = todayLogicalDate
            }
        }
    }

    suspend fun updateProgramStartDate(startDate: String) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.PROGRAM_START_DATE] = startDate
        }
    }

    suspend fun updateRolloverCursor(lastEvaluatedDate: String, consecutiveStudyMisses: Int) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.LAST_EVALUATED_LOGICAL_DATE] = lastEvaluatedDate
            prefs[Keys.CONSECUTIVE_STUDY_MISSES] = consecutiveStudyMisses
        }
    }

    suspend fun startStudySegment(
        segmentStartMillis: Long,
        logicalDate: String,
        accumulatedBeforeSegmentSeconds: Long
    ) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.STUDY_TIMER_RUNNING] = true
            prefs[Keys.STUDY_ACTIVE_SEGMENT_START_MILLIS] = segmentStartMillis
            prefs[Keys.STUDY_ACTIVE_LOGICAL_DATE] = logicalDate
            prefs[Keys.STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT] = accumulatedBeforeSegmentSeconds
        }
    }

    suspend fun stopStudySegment(newAccumulatedSeconds: Long) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.STUDY_TIMER_RUNNING] = false
            prefs[Keys.STUDY_ACTIVE_SEGMENT_START_MILLIS] = 0L
            prefs[Keys.STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT] = newAccumulatedSeconds
        }
    }

    suspend fun resetStudyAccumulatedForNewDay(accumulatedSeconds: Long, logicalDate: String) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.STUDY_ACTIVE_LOGICAL_DATE] = logicalDate
            prefs[Keys.STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT] = accumulatedSeconds
        }
    }

    suspend fun startWalkSession(startMillis: Long, logicalDate: String) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.WALK_TIMER_RUNNING] = true
            prefs[Keys.WALK_START_MILLIS] = startMillis
            prefs[Keys.WALK_LOGICAL_DATE] = logicalDate
            prefs[Keys.WALK_INITIAL_SENSOR_STEPS] = -1
            prefs[Keys.WALK_ACCUMULATED_BEFORE_RESET_STEPS] = 0
            prefs[Keys.WALK_CURRENT_SESSION_STEPS] = 0
        }
    }

    suspend fun updateWalkSteps(
        initialSensorSteps: Int? = null,
        accumulatedBeforeResetSteps: Int? = null,
        currentSessionSteps: Int
    ) {
        context.m6DataStore.edit { prefs ->
            if (initialSensorSteps != null) {
                prefs[Keys.WALK_INITIAL_SENSOR_STEPS] = initialSensorSteps
            }
            if (accumulatedBeforeResetSteps != null) {
                prefs[Keys.WALK_ACCUMULATED_BEFORE_RESET_STEPS] = accumulatedBeforeResetSteps
            }
            prefs[Keys.WALK_CURRENT_SESSION_STEPS] = currentSessionSteps
        }
    }

    suspend fun stopWalkSession() {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.WALK_TIMER_RUNNING] = false
            prefs[Keys.WALK_START_MILLIS] = 0L
            prefs[Keys.WALK_LOGICAL_DATE] = ""
            prefs[Keys.WALK_INITIAL_SENSOR_STEPS] = -1
            prefs[Keys.WALK_ACCUMULATED_BEFORE_RESET_STEPS] = 0
            prefs[Keys.WALK_CURRENT_SESSION_STEPS] = 0
        }
    }

    suspend fun startSleep(startMillis: Long) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.SLEEP_TIMER_RUNNING] = true
            prefs[Keys.SLEEP_START_MILLIS] = startMillis
        }
    }

    suspend fun stopSleep() {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.SLEEP_TIMER_RUNNING] = false
            prefs[Keys.SLEEP_START_MILLIS] = 0L
        }
    }

    suspend fun markScreenAlert2hSent(logicalDate: String) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.SCREEN_ALERT_2H_SENT_DATE] = logicalDate
        }
    }

    suspend fun markScreenAlert2h30Sent(logicalDate: String) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.SCREEN_ALERT_2H30_SENT_DATE] = logicalDate
        }
    }

    suspend fun setScreenTimeOffset(logicalDate: String, offsetMinutes: Int) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.SCREEN_TIME_OFFSET_DATE] = logicalDate
            prefs[Keys.SCREEN_TIME_OFFSET_MINUTES] = offsetMinutes
        }
    }

    suspend fun setReduceMotionOverride(enabled: Boolean) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.REDUCE_MOTION_OVERRIDE] = enabled
        }
    }

    suspend fun markTargetsRecalibratedV3() {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.TARGETS_RECALIBRATED_V3] = true
            prefs[Keys.CONSECUTIVE_STUDY_MISSES] = 0
        }
    }

    suspend fun restoreBackupMeta(
        programStartDate: String,
        lastEvaluatedLogicalDate: String,
        consecutiveStudyMisses: Int
    ) {
        context.m6DataStore.edit { prefs ->
            prefs[Keys.PROGRAM_START_DATE] = programStartDate
            prefs[Keys.LAST_EVALUATED_LOGICAL_DATE] = lastEvaluatedLogicalDate
            prefs[Keys.CONSECUTIVE_STUDY_MISSES] = consecutiveStudyMisses
            prefs[Keys.STUDY_TIMER_RUNNING] = false
            prefs[Keys.STUDY_ACTIVE_SEGMENT_START_MILLIS] = 0L
            prefs[Keys.STUDY_ACCUMULATED_SECONDS_BEFORE_SEGMENT] = 0L
            prefs[Keys.WALK_TIMER_RUNNING] = false
            prefs[Keys.WALK_START_MILLIS] = 0L
            prefs[Keys.WALK_CURRENT_SESSION_STEPS] = 0
            prefs[Keys.SLEEP_TIMER_RUNNING] = false
            prefs[Keys.SLEEP_START_MILLIS] = 0L
        }
    }
}
