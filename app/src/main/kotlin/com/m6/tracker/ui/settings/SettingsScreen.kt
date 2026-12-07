package com.m6.tracker.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.TactileOutlinedButton
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.theme.M6Colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Backup & Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = M6Colors.BoneText
            )
        }

        if (state.statusMessage != null) {
            item {
                val color = if (state.isError) M6Colors.AlertRed else M6Colors.EmeraldMint
                Surface(
                    color = color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearStatusBanner() }) {
                            Text("OK", color = color)
                        }
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 18.dp) {
                Text(
                    text = "Local JSON backup",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "M6 stores all 180-day logs offline on your phone. Export a JSON snapshot anytime and restore it whenever needed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = M6Colors.MutedSilver
                )
                Spacer(modifier = Modifier.height(14.dp))
                TactilePrimaryButton(
                    text = "Export Backup (JSON)",
                    onClick = {
                        val today = LogicalDayClock.logicalDateStringFor(System.currentTimeMillis())
                        exportLauncher.launch("m6_backup_$today.json")
                    },
                    reduceMotion = state.reduceMotionOverride,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                TactileOutlinedButton(
                    text = "Import Backup (JSON)",
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    reduceMotion = state.reduceMotionOverride,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 18.dp) {
                Text(
                    text = "System Health",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(12.dp))
                PermissionRow(
                    title = "Notifications (Timers & 2h alerts)",
                    granted = state.hasNotificationPermission,
                    reduceMotion = state.reduceMotionOverride,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                PermissionRow(
                    title = "Physical Activity (Walk-only steps)",
                    granted = state.hasActivityPermission,
                    reduceMotion = state.reduceMotionOverride,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                PermissionRow(
                    title = "Usage Access (2h 30m screen limit)",
                    granted = state.hasUsageAccess,
                    reduceMotion = state.reduceMotionOverride,
                    onConfigure = {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                PermissionRow(
                    title = "Unrestricted Battery Optimization",
                    granted = state.hasBatteryExemption,
                    reduceMotion = state.reduceMotionOverride,
                    onConfigure = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }.onFailure {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    }
                )
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Program Day 1 Start",
                            style = MaterialTheme.typography.titleMedium,
                            color = M6Colors.BoneText
                        )
                        Text(
                            text = state.programStartDate.ifBlank { "Today" },
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                    TactileOutlinedButton(
                        text = "Change",
                        onClick = { showDatePicker = true },
                        reduceMotion = state.reduceMotionOverride
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reduce Motion",
                            style = MaterialTheme.typography.titleMedium,
                            color = M6Colors.BoneText
                        )
                        Text(
                            text = "Skips particle explosion & entrance animations",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                    Switch(
                        checked = state.reduceMotionOverride,
                        onCheckedChange = { viewModel.setReduceMotionOverride(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = M6Colors.OledBlack,
                            checkedTrackColor = M6Colors.PureWhite
                        )
                    )
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 18.dp) {
                Text(
                    text = "Offline guarantee",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "M6 v1.0 • Zero internet permission, zero cloud servers, zero telemetry.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = M6Colors.MutedSilver
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = M6Colors.CardSurface,
            title = { Text("Restore Backup?", color = M6Colors.BoneText) },
            text = {
                Text(
                    text = "Importing this JSON file will replace all current local logs on this phone. Continue?",
                    color = M6Colors.MutedSilver
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri?.let { viewModel.importBackup(it) }
                        pendingImportUri = null
                    }
                ) {
                    Text("Restore", color = M6Colors.PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text("Cancel", color = M6Colors.MutedSilver)
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            viewModel.updateProgramStartDateFromUtcMillis(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set Day 1", color = M6Colors.PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = M6Colors.MutedSilver)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    reduceMotion: Boolean,
    onConfigure: () -> Unit
) {
    val dotColor = if (granted) M6Colors.EmeraldMint else M6Colors.SignalAmber
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = M6Colors.BoneText
                )
                Text(
                    text = if (granted) "Active / Unrestricted" else "Needs attention",
                    style = MaterialTheme.typography.labelSmall,
                    color = dotColor
                )
            }
        }
        if (!granted) {
            TactileOutlinedButton(
                text = "Fix",
                onClick = onConfigure,
                reduceMotion = reduceMotion,
                borderColor = M6Colors.SignalAmber,
                textColor = M6Colors.SignalAmber
            )
        }
    }
}
