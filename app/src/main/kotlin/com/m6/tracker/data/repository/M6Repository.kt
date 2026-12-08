package com.m6.tracker.data.repository

import com.m6.tracker.data.local.datastore.ActiveTimerState
import com.m6.tracker.data.local.datastore.M6Preferences
import com.m6.tracker.data.local.db.ChecklistTemplateEntity
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.data.local.db.DailyTickEntity
import com.m6.tracker.data.local.db.EarningEntryEntity
import com.m6.tracker.data.local.db.M6Dao
import com.m6.tracker.data.local.db.SleepSessionEntity
import com.m6.tracker.data.local.db.StudySessionEntity
import com.m6.tracker.data.local.db.WalkSessionEntity
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class M6Repository(
    private val dao: M6Dao,
    private val prefs: M6Preferences
) {
    private val mutex = Mutex()

    val activeTimerState: Flow<ActiveTimerState> = prefs.stateFlow

    fun observeDailyLog(logicalDate: String): Flow<DailyLogEntity?> = dao.observeDailyLog(logicalDate)

    fun observeAllDailyLogs(): Flow<List<DailyLogEntity>> = dao.observeAllDailyLogs()

    fun observeEarningEntries(logicalDate: String): Flow<List<EarningEntryEntity>> =
        dao.observeEarningEntriesForDate(logicalDate)

    fun observeWalkSessions(logicalDate: String): Flow<List<WalkSessionEntity>> =
        dao.observeWalkSessionsForDate(logicalDate)

    fun observeSleepSessions(logicalDate: String): Flow<List<SleepSessionEntity>> =
        dao.observeSleepSessionsForDate(logicalDate)

    fun observeActiveChecklistTemplates(): Flow<List<ChecklistTemplateEntity>> =
        dao.observeActiveChecklistTemplates()

    fun observeDailyTicks(logicalDate: String): Flow<List<DailyTickEntity>> =
        dao.observeDailyTicksForDate(logicalDate)

    fun observeStudySessions(logicalDate: String): Flow<List<StudySessionEntity>> =
        dao.observeStudySessionsForDate(logicalDate)

    suspend fun ensureTodayAndRollover(nowMillis: Long = System.currentTimeMillis()): DailyLogEntity =
        mutex.withLock {
            ensureTodayAndRolloverLocked(nowMillis)
        }

    private suspend fun ensureTodayAndRolloverLocked(nowMillis: Long): DailyLogEntity {
        val today = LogicalDayClock.logicalDateFor(nowMillis)
        val todayStr = today.toString()
        prefs.ensureInitialized(todayStr)

        var state = prefs.getSnapshot()
        val programStart = runCatching { LocalDate.parse(state.programStartDate) }.getOrElse { today }

        // If study timer was left running across one or more 4:00 AM boundaries, split up to today's 4:00 AM
        if (state.studyRunning && state.studySegmentStartMillis > 0L) {
            val todayStartMillis = LogicalDayClock.logicalDayStartMillis(today)
            if (state.studySegmentStartMillis < todayStartMillis) {
                val slices = LogicalDayClock.splitAcrossLogicalDays(
                    startMillis = state.studySegmentStartMillis,
                    endMillis = todayStartMillis
                )
                for (slice in slices) {
                    val sliceDate = LocalDate.parse(slice.logicalDate)
                    val log = getOrCreateLog(slice.logicalDate, LogicalDayClock.dayNumberFor(programStart, sliceDate))
                    dao.insertStudySession(
                        StudySessionEntity(
                            logicalDate = slice.logicalDate,
                            startTimeMillis = slice.startMillis,
                            endTimeMillis = slice.endMillis,
                            durationSeconds = slice.durationSeconds
                        )
                    )
                    dao.upsertDailyLog(
                        log.copy(
                            studyCompletedSeconds = log.studyCompletedSeconds + slice.durationSeconds,
                            updatedAtMillis = nowMillis
                        )
                    )
                }
                prefs.startStudySegment(
                    segmentStartMillis = todayStartMillis,
                    logicalDate = todayStr,
                    accumulatedBeforeSegmentSeconds = 0L
                )
                state = prefs.getSnapshot()
            }
        }

        val lastEvaluated = runCatching { LocalDate.parse(state.lastEvaluatedLogicalDate) }
            .getOrElse { today }

        if (lastEvaluated.isBefore(today)) {
            val seedMap = mutableMapOf<LocalDate, RolloverEngine.RolloverDayRecord>()
            var probe = lastEvaluated
            while (!probe.isAfter(today)) {
                val existing = dao.getDailyLog(probe.toString())
                if (existing != null) {
                    seedMap[probe] = RolloverEngine.RolloverDayRecord(
                        logicalDate = probe,
                        studyTargetMinutes = existing.studyTargetMinutes,
                        studyPenaltyMinutes = existing.studyPenaltyMinutes,
                        studyCompletedSeconds = existing.studyCompletedSeconds,
                        consecutiveMissesAtEnd = existing.consecutiveMissesAtEnd,
                        earningTargetInr = existing.earningTargetInr,
                        earningLoggedInr = existing.earningLoggedInr,
                        isRolledOver = existing.isRolledOver
                    )
                }
                probe = probe.plusDays(1)
            }

            val catchUp = RolloverEngine.runCatchUpRollover(
                existingRecords = seedMap,
                lastEvaluatedDate = lastEvaluated,
                currentLogicalDate = today,
                initialConsecutiveMisses = state.consecutiveStudyMisses
            )

            catchUp.updatedRecords.forEach { (date, rec) ->
                val dateStr = date.toString()
                val existing = dao.getDailyLog(dateStr)
                if (existing == null) {
                    dao.upsertDailyLog(
                        DailyLogEntity(
                            logicalDate = dateStr,
                            dayNumber = LogicalDayClock.dayNumberFor(programStart, date),
                            studyTargetMinutes = rec.studyTargetMinutes,
                            studyPenaltyMinutes = rec.studyPenaltyMinutes,
                            studyCompletedSeconds = rec.studyCompletedSeconds,
                            consecutiveMissesAtEnd = rec.consecutiveMissesAtEnd,
                            earningTargetInr = rec.earningTargetInr,
                            earningLoggedInr = rec.earningLoggedInr,
                            isRolledOver = rec.isRolledOver,
                            updatedAtMillis = nowMillis
                        )
                    )
                } else if (existing.isRolledOver != rec.isRolledOver ||
                    existing.studyTargetMinutes != rec.studyTargetMinutes ||
                    existing.earningTargetInr != rec.earningTargetInr ||
                    existing.consecutiveMissesAtEnd != rec.consecutiveMissesAtEnd
                ) {
                    dao.upsertDailyLog(
                        existing.copy(
                            studyTargetMinutes = rec.studyTargetMinutes,
                            studyPenaltyMinutes = rec.studyPenaltyMinutes,
                            consecutiveMissesAtEnd = rec.consecutiveMissesAtEnd,
                            earningTargetInr = rec.earningTargetInr,
                            isRolledOver = rec.isRolledOver,
                            updatedAtMillis = nowMillis
                        )
                    )
                }
            }

            prefs.updateRolloverCursor(todayStr, catchUp.consecutiveStudyMisses)
        }

        var todayLog = getOrCreateLog(todayStr, LogicalDayClock.dayNumberFor(programStart, today))
        if (!state.targetsRecalibratedV3) {
            if (!todayLog.isRolledOver) {
                todayLog = todayLog.copy(
                    studyTargetMinutes = RolloverEngine.BASE_STUDY_MINUTES,
                    studyPenaltyMinutes = 0,
                    earningTargetInr = RolloverEngine.BASE_EARNING_INR,
                    updatedAtMillis = nowMillis
                )
                dao.upsertDailyLog(todayLog)
            }
            prefs.markTargetsRecalibratedV3()
            state = prefs.getSnapshot()
        }
        if (!state.studyRunning && state.studyActiveLogicalDate != todayStr) {
            prefs.resetStudyAccumulatedForNewDay(todayLog.studyCompletedSeconds, todayStr)
        }
        return todayLog
    }

    private suspend fun getOrCreateLog(logicalDate: String, dayNumber: Int): DailyLogEntity {
        return dao.getDailyLog(logicalDate) ?: DailyLogEntity(
            logicalDate = logicalDate,
            dayNumber = dayNumber
        ).also { dao.upsertDailyLog(it) }
    }

    suspend fun startOrResumeStudy(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (state.studyRunning) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        prefs.startStudySegment(
            segmentStartMillis = nowMillis,
            logicalDate = todayLog.logicalDate,
            accumulatedBeforeSegmentSeconds = todayLog.studyCompletedSeconds
        )
    }

    suspend fun pauseStudy(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (!state.studyRunning || state.studySegmentStartMillis <= 0L) return@withLock

        val programStart = runCatching { LocalDate.parse(state.programStartDate) }
            .getOrElse { LogicalDayClock.logicalDateFor(nowMillis) }

        val slices = LogicalDayClock.splitAcrossLogicalDays(
            startMillis = state.studySegmentStartMillis,
            endMillis = nowMillis
        )
        for (slice in slices) {
            val sliceDate = LocalDate.parse(slice.logicalDate)
            val log = getOrCreateLog(slice.logicalDate, LogicalDayClock.dayNumberFor(programStart, sliceDate))
            dao.insertStudySession(
                StudySessionEntity(
                    logicalDate = slice.logicalDate,
                    startTimeMillis = slice.startMillis,
                    endTimeMillis = slice.endMillis,
                    durationSeconds = slice.durationSeconds
                )
            )
            dao.upsertDailyLog(
                log.copy(
                    studyCompletedSeconds = log.studyCompletedSeconds + slice.durationSeconds,
                    updatedAtMillis = nowMillis
                )
            )
        }
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        prefs.stopStudySegment(todayLog.studyCompletedSeconds)
    }

    suspend fun startWalk(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (state.walkRunning) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        prefs.startWalkSession(nowMillis, todayLog.logicalDate)
    }

    suspend fun updateWalkStepReading(sensorTotalSteps: Int) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (!state.walkRunning) return@withLock
        when {
            state.walkInitialSensorSteps < 0 -> {
                // First sensor event of this walk session sets baseline
                prefs.updateWalkSteps(
                    initialSensorSteps = sensorTotalSteps,
                    accumulatedBeforeResetSteps = state.walkAccumulatedBeforeResetSteps,
                    currentSessionSteps = state.walkCurrentSessionSteps
                )
            }
            sensorTotalSteps < state.walkInitialSensorSteps -> {
                // Phone rebooted mid-walk and hardware TYPE_STEP_COUNTER reset to 0:
                // preserve prior session steps and re-anchor baseline to current counter.
                val preserved = state.walkCurrentSessionSteps
                prefs.updateWalkSteps(
                    initialSensorSteps = sensorTotalSteps,
                    accumulatedBeforeResetSteps = preserved,
                    currentSessionSteps = preserved
                )
            }
            else -> {
                val delta = sensorTotalSteps - state.walkInitialSensorSteps
                val totalSessionSteps = (state.walkAccumulatedBeforeResetSteps + delta).coerceAtLeast(0)
                prefs.updateWalkSteps(
                    currentSessionSteps = totalSessionSteps
                )
            }
        }
    }

    suspend fun incrementWalkStepFallback() = mutex.withLock {
        val state = prefs.getSnapshot()
        if (!state.walkRunning) return@withLock
        prefs.updateWalkSteps(
            currentSessionSteps = state.walkCurrentSessionSteps + 1
        )
    }

    suspend fun stopWalk(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (!state.walkRunning || state.walkStartMillis <= 0L) return@withLock

        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val targetDate = state.walkLogicalDate.ifBlank { todayLog.logicalDate }
        val targetParsed = LocalDate.parse(targetDate)
        val programStart = runCatching { LocalDate.parse(state.programStartDate) }.getOrElse { targetParsed }
        val log = getOrCreateLog(targetDate, LogicalDayClock.dayNumberFor(programStart, targetParsed))

        val durationSeconds = ((nowMillis - state.walkStartMillis) / 1000L).coerceAtLeast(1L)
        val steps = state.walkCurrentSessionSteps.coerceAtLeast(0)

        dao.insertWalkSession(
            WalkSessionEntity(
                logicalDate = targetDate,
                startTimeMillis = state.walkStartMillis,
                endTimeMillis = nowMillis,
                durationSeconds = durationSeconds,
                steps = steps
            )
        )
        dao.upsertDailyLog(
            log.copy(
                walkDurationSeconds = log.walkDurationSeconds + durationSeconds,
                walkSteps = log.walkSteps + steps,
                updatedAtMillis = nowMillis
            )
        )
        prefs.stopWalkSession()
    }

    suspend fun logEarning(
        amountInr: Int,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ) = adjustEarning(deltaInr = amountInr, note = note, nowMillis = nowMillis)

    suspend fun adjustEarning(
        deltaInr: Int,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (deltaInr == 0) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val nextTotal = (todayLog.earningLoggedInr + deltaInr).coerceAtLeast(0)
        val actualDelta = nextTotal - todayLog.earningLoggedInr
        if (actualDelta == 0) return@withLock

        val resolvedNote = note.trim().ifBlank {
            if (actualDelta > 0) "Added" else "Subtracted"
        }
        dao.insertEarningEntry(
            EarningEntryEntity(
                logicalDate = todayLog.logicalDate,
                amountInr = actualDelta,
                note = resolvedNote,
                timestampMillis = nowMillis
            )
        )
        dao.upsertDailyLog(
            todayLog.copy(
                earningLoggedInr = nextTotal,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun adjustStudyMinutes(
        deltaMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (deltaMinutes == 0) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val nextSeconds = (todayLog.studyCompletedSeconds + deltaMinutes * 60L).coerceAtLeast(0L)
        val actualDelta = nextSeconds - todayLog.studyCompletedSeconds
        if (actualDelta == 0L) return@withLock

        dao.insertStudySession(
            StudySessionEntity(
                logicalDate = todayLog.logicalDate,
                startTimeMillis = nowMillis,
                endTimeMillis = nowMillis,
                durationSeconds = actualDelta
            )
        )
        dao.upsertDailyLog(
            todayLog.copy(
                studyCompletedSeconds = nextSeconds,
                updatedAtMillis = nowMillis
            )
        )
        val state = prefs.getSnapshot()
        if (!state.studyRunning) {
            prefs.resetStudyAccumulatedForNewDay(nextSeconds, todayLog.logicalDate)
        }
    }

    suspend fun adjustWalk(
        deltaMinutes: Int,
        deltaSteps: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (deltaMinutes == 0 && deltaSteps == 0) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val nextSeconds = (todayLog.walkDurationSeconds + deltaMinutes * 60L).coerceAtLeast(0L)
        val nextSteps = (todayLog.walkSteps + deltaSteps).coerceAtLeast(0)
        val actualSec = nextSeconds - todayLog.walkDurationSeconds
        val actualSteps = nextSteps - todayLog.walkSteps
        if (actualSec == 0L && actualSteps == 0) return@withLock

        dao.insertWalkSession(
            WalkSessionEntity(
                logicalDate = todayLog.logicalDate,
                startTimeMillis = nowMillis,
                endTimeMillis = nowMillis,
                durationSeconds = actualSec,
                steps = actualSteps
            )
        )
        dao.upsertDailyLog(
            todayLog.copy(
                walkDurationSeconds = nextSeconds,
                walkSteps = nextSteps,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun adjustScreenTimeMinutes(
        deltaMinutes: Int,
        rawUsageMinutes: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (deltaMinutes == 0) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val state = prefs.getSnapshot()
        val currentOffset = if (state.screenTimeOffsetDate == todayLog.logicalDate) {
            state.screenTimeOffsetMinutes
        } else 0
        val currentTotal = rawUsageMinutes?.let { (it + currentOffset).coerceAtLeast(0) }
            ?: todayLog.screenTimeMinutes
        val nextTotal = (currentTotal + deltaMinutes).coerceAtLeast(0)
        val actualDelta = nextTotal - currentTotal
        val newOffset = currentOffset + actualDelta
        prefs.setScreenTimeOffset(todayLog.logicalDate, newOffset)
        dao.upsertDailyLog(
            todayLog.copy(
                screenTimeMinutes = nextTotal,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun adjustSleepMinutes(
        deltaMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (deltaMinutes == 0) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val logicalDate = LocalDate.parse(todayLog.logicalDate)
        val resetMillis = LogicalDayClock.sleepDisplayResetMillis(logicalDate)

        val actualDelta: Long = if (nowMillis < resetMillis) {
            val nextMinutes = (todayLog.sleepDurationMinutes + deltaMinutes.toLong()).coerceAtLeast(0L)
            nextMinutes - todayLog.sleepDurationMinutes
        } else {
            val sessionsToday = dao.getSleepSessionsForDate(todayLog.logicalDate)
            val postResetTotal = LogicalDayClock.computeSleepDisplayMinutes(
                logicalDate = logicalDate,
                totalSleepMinutesToday = todayLog.sleepDurationMinutes,
                sessionWakeAndDurations = sessionsToday.map { it.wakeTimeMillis to it.durationMinutes },
                nowMillis = nowMillis
            )
            val nextPostReset = (postResetTotal + deltaMinutes.toLong()).coerceAtLeast(0L)
            (nextPostReset - postResetTotal).coerceAtLeast(-todayLog.sleepDurationMinutes)
        }
        if (actualDelta == 0L) return@withLock

        val nextTotalMinutes = (todayLog.sleepDurationMinutes + actualDelta).coerceAtLeast(0L)
        dao.insertSleepSession(
            SleepSessionEntity(
                logicalDate = todayLog.logicalDate,
                sleepStartMillis = nowMillis,
                wakeTimeMillis = nowMillis,
                durationMinutes = actualDelta
            )
        )
        dao.upsertDailyLog(
            todayLog.copy(
                sleepDurationMinutes = nextTotalMinutes,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun addChecklistTemplate(
        title: String,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return@withLock
        ensureTodayAndRolloverLocked(nowMillis)
        val nextOrder = (dao.getMaxChecklistSortOrder() ?: -1) + 1
        dao.insertChecklistTemplate(
            ChecklistTemplateEntity(
                title = cleaned,
                sortOrder = nextOrder,
                isArchived = false,
                createdAtMillis = nowMillis
            )
        )
    }

    suspend fun archiveChecklistTemplate(id: Long) = mutex.withLock {
        dao.archiveChecklistTemplate(id)
    }

    suspend fun toggleDailyTick(
        tickKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val existing = dao.getDailyTick(todayLog.logicalDate, tickKey)
        val nextCompleted = !(existing?.completed ?: false)
        dao.upsertDailyTick(
            DailyTickEntity(
                logicalDate = todayLog.logicalDate,
                tickKey = tickKey,
                completed = nextCompleted,
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun setDailyTicksBatch(
        tickKeys: List<String>,
        completed: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) = mutex.withLock {
        if (tickKeys.isEmpty()) return@withLock
        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val entries = tickKeys.distinct().map { key ->
            DailyTickEntity(
                logicalDate = todayLog.logicalDate,
                tickKey = key,
                completed = completed,
                updatedAtMillis = nowMillis
            )
        }
        dao.upsertDailyTicks(entries)
    }

    suspend fun startSleep(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (state.sleepRunning) return@withLock
        ensureTodayAndRolloverLocked(nowMillis)
        prefs.startSleep(nowMillis)
    }

    suspend fun stopSleep(nowMillis: Long = System.currentTimeMillis()) = mutex.withLock {
        val state = prefs.getSnapshot()
        if (!state.sleepRunning || state.sleepStartMillis <= 0L) return@withLock

        val todayLog = ensureTodayAndRolloverLocked(nowMillis)
        val durationMinutes = ((nowMillis - state.sleepStartMillis) / 60_000L).coerceAtLeast(1L)

        dao.insertSleepSession(
            SleepSessionEntity(
                logicalDate = todayLog.logicalDate,
                sleepStartMillis = state.sleepStartMillis,
                wakeTimeMillis = nowMillis,
                durationMinutes = durationMinutes
            )
        )
        dao.upsertDailyLog(
            todayLog.copy(
                sleepDurationMinutes = todayLog.sleepDurationMinutes + durationMinutes,
                updatedAtMillis = nowMillis
            )
        )
        prefs.stopSleep()
    }

    suspend fun updateTodayScreenTime(rawMinutes: Int, nowMillis: Long = System.currentTimeMillis()) =
        mutex.withLock {
            val todayLog = ensureTodayAndRolloverLocked(nowMillis)
            val state = prefs.getSnapshot()
            val offset = if (state.screenTimeOffsetDate == todayLog.logicalDate) {
                state.screenTimeOffsetMinutes
            } else 0
            val effectiveMinutes = (rawMinutes + offset).coerceAtLeast(0)
            if (todayLog.screenTimeMinutes != effectiveMinutes) {
                dao.upsertDailyLog(
                    todayLog.copy(
                        screenTimeMinutes = effectiveMinutes,
                        updatedAtMillis = nowMillis
                    )
                )
            }
        }

    suspend fun markScreenAlert2hSent(logicalDate: String) = prefs.markScreenAlert2hSent(logicalDate)

    suspend fun markScreenAlert2h30Sent(logicalDate: String) = prefs.markScreenAlert2h30Sent(logicalDate)

    suspend fun setReduceMotionOverride(enabled: Boolean) = prefs.setReduceMotionOverride(enabled)

    suspend fun updateProgramStartDate(newStartDate: LocalDate) = mutex.withLock {
        val newStartStr = newStartDate.toString()
        prefs.updateProgramStartDate(newStartStr)
        val logs = dao.getAllDailyLogsAsc()
        if (logs.isNotEmpty()) {
            val updated = logs.map { log ->
                val d = LocalDate.parse(log.logicalDate)
                log.copy(dayNumber = LogicalDayClock.dayNumberFor(newStartDate, d))
            }
            dao.upsertDailyLogs(updated)
        }
    }
}
