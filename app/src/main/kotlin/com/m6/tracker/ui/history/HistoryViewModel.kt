package com.m6.tracker.ui.history

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m6.tracker.M6Application
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.domain.LogicalDayClock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

@Immutable
data class HeatmapCell(
    val dayNumber: Int,
    val logicalDate: String,
    val log: DailyLogEntity?,
    val isFuture: Boolean,
    val isToday: Boolean
)

@Immutable
data class HistoryUiState(
    val cells: List<HeatmapCell> = emptyList(),
    val logsDesc: List<DailyLogEntity> = emptyList(),
    val currentDayNumber: Int = 1
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as M6Application
    private val repository = app.repository

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllDailyLogs(),
        repository.activeTimerState
    ) { logsDesc, timerState ->
        val today = LogicalDayClock.logicalDateFor(System.currentTimeMillis())
        val programStart = runCatching { LocalDate.parse(timerState.programStartDate) }.getOrElse { today }
        val currentDayNumber = LogicalDayClock.dayNumberFor(programStart, today)

        val logByDate = logsDesc.associateBy { it.logicalDate }
        val cells = (1..LogicalDayClock.TOTAL_PROGRAM_DAYS).map { dayIndex ->
            val date = programStart.plusDays((dayIndex - 1).toLong())
            val dateStr = date.toString()
            HeatmapCell(
                dayNumber = dayIndex,
                logicalDate = dateStr,
                log = logByDate[dateStr],
                isFuture = date.isAfter(today),
                isToday = date == today
            )
        }

        HistoryUiState(
            cells = cells,
            logsDesc = logsDesc,
            currentDayNumber = currentDayNumber
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HistoryUiState()
    )
}
