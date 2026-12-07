package com.m6.tracker.ui.dashboard

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m6.tracker.M6Application
import com.m6.tracker.data.local.datastore.ActiveTimerState
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.data.local.db.EarningEntryEntity
import com.m6.tracker.data.local.db.SleepSessionEntity
import com.m6.tracker.data.local.db.StudySessionEntity
import com.m6.tracker.data.local.db.WalkSessionEntity
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.service.NotificationHelper
import com.m6.tracker.service.StudyWalkForegroundService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DashboardUiState(
    val logicalDate: String = "",
    val dayNumber: Int = 1,
    val studyTargetMinutes: Int = RolloverEngine.BASE_STUDY_MINUTES,
    val studyPenaltyMinutes: Int = 0,
    val studyLiveSeconds: Long = 0L,
    val studyRunning: Boolean = false,
    val consecutiveStudyMisses: Int = 0,
    val todayStudySessions: List<StudySessionEntity> = emptyList(),
    val walkLiveSeconds: Long = 0L,
    val walkLiveSteps: Int = 0,
    val walkRunning: Boolean = false,
    val todayWalkSessions: List<WalkSessionEntity> = emptyList(),
    val hasUsageAccess: Boolean = false,
    val screenTimeMinutes: Int = 0,
    val earningTargetInr: Int = RolloverEngine.BASE_EARNING_INR,
    val earningLoggedInr: Int = 0,
    val todayEarnings: List<EarningEntryEntity> = emptyList(),
    val sleepRunning: Boolean = false,
    val sleepLiveElapsedSeconds: Long = 0L,
    val sleepLoggedMinutesToday: Long = 0L,
    val todaySleepSessions: List<SleepSessionEntity> = emptyList(),
    val reduceMotion: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as M6Application
    private val repository = app.repository
    private val screenTimeTracker = app.screenTimeTracker

    private val nowMillisFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private val hasUsageAccessFlow = MutableStateFlow(screenTimeTracker.hasUsageAccessPermission())
    private val currentLogicalDateFlow = nowMillisFlow
        .map { LogicalDayClock.logicalDateStringFor(it) }

    init {
        viewModelScope.launch {
            repository.ensureTodayAndRollover()
            refreshScreenTime()
        }
        viewModelScope.launch {
            var lastDate = ""
            currentLogicalDateFlow.collect { logicalDate ->
                if (lastDate != logicalDate) {
                    lastDate = logicalDate
                    repository.ensureTodayAndRollover()
                    refreshScreenTime()
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                refreshScreenTime()
            }
        }
    }

    fun refreshScreenTime() {
        viewModelScope.launch {
            val granted = screenTimeTracker.hasUsageAccessPermission()
            hasUsageAccessFlow.value = granted
            val now = System.currentTimeMillis()
            val todayLog = repository.ensureTodayAndRollover(now)
            if (granted) {
                val rawMinutes = screenTimeTracker.getTodayScreenTimeMinutes(now)
                repository.updateTodayScreenTime(rawMinutes, now)

                val state = app.preferences.getSnapshot()
                val offset = if (state.screenTimeOffsetDate == todayLog.logicalDate) state.screenTimeOffsetMinutes else 0
                val usedMinutes = (rawMinutes + offset).coerceAtLeast(0)
                if (usedMinutes >= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES &&
                    state.screenAlert2h30SentDate != todayLog.logicalDate
                ) {
                    NotificationHelper.sendScreenTimeWarning(app, isLimitReached = true, usedMinutes = usedMinutes)
                    repository.markScreenAlert2h30Sent(todayLog.logicalDate)
                } else if (usedMinutes >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES &&
                    state.screenAlert2hSentDate != todayLog.logicalDate
                ) {
                    NotificationHelper.sendScreenTimeWarning(app, isLimitReached = false, usedMinutes = usedMinutes)
                    repository.markScreenAlert2hSent(todayLog.logicalDate)
                }
            }
        }
    }

    private val todayLogFlow = currentLogicalDateFlow.flatMapLatest { repository.observeDailyLog(it) }
    private val todayStudyFlow = currentLogicalDateFlow.flatMapLatest { repository.observeStudySessions(it) }
    private val todayWalkFlow = currentLogicalDateFlow.flatMapLatest { repository.observeWalkSessions(it) }
    private val todayEarningsFlow = currentLogicalDateFlow.flatMapLatest { repository.observeEarningEntries(it) }
    private val todaySleepFlow = currentLogicalDateFlow.flatMapLatest { repository.observeSleepSessions(it) }

    private val sessionsTupleFlow = combine(
        todayStudyFlow,
        todayWalkFlow,
        todayEarningsFlow,
        todaySleepFlow
    ) { study, walk, earn, sleep ->
        SessionsBundle(study, walk, earn, sleep)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        nowMillisFlow,
        repository.activeTimerState,
        todayLogFlow,
        sessionsTupleFlow,
        hasUsageAccessFlow
    ) { nowMillis, timerState, dailyLog, sessions, hasUsage ->
        buildUiState(nowMillis, timerState, dailyLog, sessions, hasUsage)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState(
            logicalDate = LogicalDayClock.logicalDateStringFor(System.currentTimeMillis()),
            hasUsageAccess = screenTimeTracker.hasUsageAccessPermission()
        )
    )

    private fun buildUiState(
        nowMillis: Long,
        timerState: ActiveTimerState,
        dailyLog: DailyLogEntity?,
        sessions: SessionsBundle,
        hasUsageAccess: Boolean
    ): DashboardUiState {
        val logicalDate = dailyLog?.logicalDate ?: LogicalDayClock.logicalDateStringFor(nowMillis)

        val studyBaseSeconds = dailyLog?.studyCompletedSeconds
            ?: if (timerState.studyActiveLogicalDate == logicalDate) timerState.studyAccumulatedBeforeSegmentSeconds else 0L
        val studyActiveDelta = if (timerState.studyRunning && timerState.studySegmentStartMillis > 0L) {
            val todayStart = LogicalDayClock.logicalDayStartMillis(LogicalDayClock.logicalDateFor(nowMillis))
            val effectiveStart = maxOf(timerState.studySegmentStartMillis, todayStart)
            ((nowMillis - effectiveStart) / 1000L).coerceAtLeast(0L)
        } else 0L

        val walkBaseSeconds = dailyLog?.walkDurationSeconds ?: 0L
        val walkActiveDelta = if (timerState.walkRunning && timerState.walkStartMillis > 0L) {
            ((nowMillis - timerState.walkStartMillis) / 1000L).coerceAtLeast(0L)
        } else 0L
        val walkStepsTotal = (dailyLog?.walkSteps ?: 0) +
            if (timerState.walkRunning) timerState.walkCurrentSessionSteps else 0

        val sleepElapsedSeconds = if (timerState.sleepRunning && timerState.sleepStartMillis > 0L) {
            ((nowMillis - timerState.sleepStartMillis) / 1000L).coerceAtLeast(0L)
        } else 0L

        return DashboardUiState(
            logicalDate = logicalDate,
            dayNumber = dailyLog?.dayNumber ?: 1,
            studyTargetMinutes = dailyLog?.studyTargetMinutes ?: RolloverEngine.BASE_STUDY_MINUTES,
            studyPenaltyMinutes = dailyLog?.studyPenaltyMinutes ?: 0,
            studyLiveSeconds = studyBaseSeconds + studyActiveDelta,
            studyRunning = timerState.studyRunning,
            consecutiveStudyMisses = timerState.consecutiveStudyMisses,
            todayStudySessions = sessions.study,
            walkLiveSeconds = walkBaseSeconds + walkActiveDelta,
            walkLiveSteps = walkStepsTotal,
            walkRunning = timerState.walkRunning,
            todayWalkSessions = sessions.walk,
            hasUsageAccess = hasUsageAccess,
            screenTimeMinutes = dailyLog?.screenTimeMinutes ?: 0,
            earningTargetInr = dailyLog?.earningTargetInr ?: RolloverEngine.BASE_EARNING_INR,
            earningLoggedInr = dailyLog?.earningLoggedInr ?: 0,
            todayEarnings = sessions.earnings,
            sleepRunning = timerState.sleepRunning,
            sleepLiveElapsedSeconds = sleepElapsedSeconds,
            sleepLoggedMinutesToday = dailyLog?.sleepDurationMinutes ?: 0L,
            todaySleepSessions = sessions.sleep,
            reduceMotion = timerState.reduceMotionOverride
        )
    }

    fun toggleStudy() {
        val running = uiState.value.studyRunning
        StudyWalkForegroundService.sendAction(
            app,
            if (running) StudyWalkForegroundService.ACTION_PAUSE_STUDY
            else StudyWalkForegroundService.ACTION_START_STUDY
        )
    }

    fun toggleWalk() {
        val running = uiState.value.walkRunning
        StudyWalkForegroundService.sendAction(
            app,
            if (running) StudyWalkForegroundService.ACTION_STOP_WALK
            else StudyWalkForegroundService.ACTION_START_WALK
        )
    }

    fun logEarning(amountInr: Int, note: String) {
        viewModelScope.launch {
            repository.adjustEarning(deltaInr = amountInr, note = note)
        }
    }

    fun adjustStudy(deltaMinutes: Int) {
        viewModelScope.launch {
            repository.adjustStudyMinutes(deltaMinutes)
        }
    }

    fun adjustWalk(deltaMinutes: Int, deltaSteps: Int) {
        viewModelScope.launch {
            repository.adjustWalk(deltaMinutes = deltaMinutes, deltaSteps = deltaSteps)
        }
    }

    fun adjustScreenTime(deltaMinutes: Int) {
        viewModelScope.launch {
            val raw = if (screenTimeTracker.hasUsageAccessPermission()) {
                screenTimeTracker.getTodayScreenTimeMinutes()
            } else null
            repository.adjustScreenTimeMinutes(deltaMinutes = deltaMinutes, rawUsageMinutes = raw)
            hasUsageAccessFlow.value = screenTimeTracker.hasUsageAccessPermission()
        }
    }

    fun adjustSleep(deltaMinutes: Int) {
        viewModelScope.launch {
            repository.adjustSleepMinutes(deltaMinutes)
        }
    }

    fun toggleSleep() {
        viewModelScope.launch {
            if (uiState.value.sleepRunning) {
                repository.stopSleep()
            } else {
                repository.startSleep()
            }
        }
    }

    private data class SessionsBundle(
        val study: List<StudySessionEntity>,
        val walk: List<WalkSessionEntity>,
        val earnings: List<EarningEntryEntity>,
        val sleep: List<SleepSessionEntity>
    )
}
