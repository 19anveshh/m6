package com.m6.tracker.data.backup

import android.content.Context
import android.net.Uri
import com.m6.tracker.data.local.datastore.M6Preferences
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.data.local.db.EarningEntryEntity
import com.m6.tracker.data.local.db.M6Dao
import com.m6.tracker.data.local.db.SleepSessionEntity
import com.m6.tracker.data.local.db.StudySessionEntity
import com.m6.tracker.data.local.db.WalkSessionEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class M6BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val programStartDate: String,
    val lastEvaluatedLogicalDate: String,
    val consecutiveStudyMisses: Int,
    val dailyLogs: List<DailyLogEntity>,
    val studySessions: List<StudySessionEntity>,
    val walkSessions: List<WalkSessionEntity>,
    val earningEntries: List<EarningEntryEntity>,
    val sleepSessions: List<SleepSessionEntity>
)

class BackupManager(
    private val context: Context,
    private val dao: M6Dao,
    private val prefs: M6Preferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToUri(uri: Uri): Result<Int> = runCatching {
        val state = prefs.getSnapshot()
        val logs = dao.getAllDailyLogsAsc()
        val payload = M6BackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            programStartDate = state.programStartDate,
            lastEvaluatedLogicalDate = state.lastEvaluatedLogicalDate,
            consecutiveStudyMisses = state.consecutiveStudyMisses,
            dailyLogs = logs,
            studySessions = dao.getAllStudySessions(),
            walkSessions = dao.getAllWalkSessions(),
            earningEntries = dao.getAllEarningEntries(),
            sleepSessions = dao.getAllSleepSessions()
        )
        val serialized = json.encodeToString(payload)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(serialized.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Unable to open output stream for backup file.")
        logs.size
    }

    suspend fun importFromUri(uri: Uri): Result<Int> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error("Unable to read backup file.")

        val payload = json.decodeFromString<M6BackupPayload>(raw)
        require(payload.schemaVersion == 1) {
            "Unsupported backup schema version: ${payload.schemaVersion}"
        }
        require(payload.programStartDate.isNotBlank()) {
            "Invalid backup: missing programStartDate."
        }
        java.time.LocalDate.parse(payload.programStartDate)
        if (payload.lastEvaluatedLogicalDate.isNotBlank()) {
            java.time.LocalDate.parse(payload.lastEvaluatedLogicalDate)
        }
        val logDates = payload.dailyLogs.map {
            java.time.LocalDate.parse(it.logicalDate)
            require(it.studyTargetMinutes in 60..1440) { "Invalid studyTargetMinutes on ${it.logicalDate}" }
            require(it.earningTargetInr >= 0) { "Invalid earningTargetInr on ${it.logicalDate}" }
            it.logicalDate
        }.toSet()
        require(payload.studySessions.all { it.logicalDate in logDates }) {
            "Backup integrity error: study session references missing day."
        }
        require(payload.walkSessions.all { it.logicalDate in logDates }) {
            "Backup integrity error: walk session references missing day."
        }
        require(payload.earningEntries.all { it.logicalDate in logDates }) {
            "Backup integrity error: earning entry references missing day."
        }
        require(payload.sleepSessions.all { it.logicalDate in logDates }) {
            "Backup integrity error: sleep session references missing day."
        }

        dao.replaceAllData(
            dailyLogs = payload.dailyLogs,
            studySessions = payload.studySessions,
            walkSessions = payload.walkSessions,
            earningEntries = payload.earningEntries,
            sleepSessions = payload.sleepSessions
        )
        prefs.restoreBackupMeta(
            programStartDate = payload.programStartDate,
            lastEvaluatedLogicalDate = payload.lastEvaluatedLogicalDate.ifBlank { payload.programStartDate },
            consecutiveStudyMisses = payload.consecutiveStudyMisses
        )
        payload.dailyLogs.size
    }
}
