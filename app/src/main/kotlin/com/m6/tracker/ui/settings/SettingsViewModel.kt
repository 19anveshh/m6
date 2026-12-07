package com.m6.tracker.ui.settings

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m6.tracker.M6Application
import com.m6.tracker.service.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@Immutable
data class SettingsUiState(
    val programStartDate: String = "",
    val reduceMotionOverride: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasActivityPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasBatteryExemption: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as M6Application
    private val repository = app.repository
    private val backupManager = app.backupManager
    private val screenTimeTracker = app.screenTimeTracker

    private val permissionTick = MutableStateFlow(0)
    private val bannerState = MutableStateFlow<Pair<String?, Boolean>>(null to false)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.activeTimerState,
        permissionTick,
        bannerState
    ) { timerState, _, banner ->
        val activityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        val powerManager = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(app.packageName) ?: false

        SettingsUiState(
            programStartDate = timerState.programStartDate,
            reduceMotionOverride = timerState.reduceMotionOverride,
            hasUsageAccess = screenTimeTracker.hasUsageAccessPermission(),
            hasActivityPermission = activityGranted,
            hasNotificationPermission = NotificationHelper.canPostNotifications(app),
            hasBatteryExemption = batteryUnrestricted,
            statusMessage = banner.first,
            isError = banner.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState()
    )

    fun refreshPermissions() {
        permissionTick.value++
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri).fold(
                onSuccess = { days ->
                    bannerState.value = "Exported JSON backup ($days day logs)." to false
                },
                onFailure = { err ->
                    bannerState.value = "Export failed: ${err.message}" to true
                }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFromUri(uri).fold(
                onSuccess = { days ->
                    repository.ensureTodayAndRollover()
                    bannerState.value = "Restored $days day logs from JSON backup." to false
                },
                onFailure = { err ->
                    bannerState.value = "Import failed: ${err.message}" to true
                }
            )
        }
    }

    fun updateProgramStartDateFromUtcMillis(utcMillis: Long) {
        viewModelScope.launch {
            val selectedDate = Instant.ofEpochMilli(utcMillis)
                .atZone(ZoneId.of("UTC"))
                .toLocalDate()
            repository.updateProgramStartDate(selectedDate)
            bannerState.value = "Program Day 1 set to $selectedDate." to false
        }
    }

    fun setReduceMotionOverride(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReduceMotionOverride(enabled)
        }
    }

    fun clearStatusBanner() {
        bannerState.value = null to false
    }
}
