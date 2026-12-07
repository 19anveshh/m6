package com.m6.tracker.ui.dashboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.GpuProgressBar
import com.m6.tracker.ui.components.PillarCard
import com.m6.tracker.ui.components.TactileOutlinedButton
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showEarningDialog by remember { mutableStateOf(false) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.toggleWalk()
    }

    // Refresh UsageStatsManager whenever user returns from Settings or resumes app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshScreenTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val completedCount = remember(state) {
        var count = 0
        if (state.studyLiveSeconds >= state.studyTargetMinutes * 60L) count++
        if (state.walkLiveSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L) count++
        if (state.hasUsageAccess && state.screenTimeMinutes <= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES) count++
        if (state.earningLoggedInr >= state.earningTargetInr) count++
        if (state.sleepLoggedMinutesToday > 0L) count++
        count
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DashboardHeader(
                dayNumber = state.dayNumber,
                logicalDate = state.logicalDate,
                completedCount = completedCount
            )
        }

        // Pillar 1: 6-Hour Study Timer + Rollover
        item {
            val targetSeconds = state.studyTargetMinutes * 60L
            val remainingSeconds = (targetSeconds - state.studyLiveSeconds).coerceAtLeast(0L)
            val isStudyDone = remainingSeconds == 0L
            val progress = if (targetSeconds > 0L) {
                state.studyLiveSeconds.toFloat() / targetSeconds.toFloat()
            } else 0f

            val badgeText = when {
                isStudyDone -> "DONE"
                state.studyRunning -> "ACTIVE"
                state.studyLiveSeconds > 0L -> "PAUSED"
                else -> "READY"
            }
            val badgeColor = when {
                isStudyDone || state.studyRunning -> M6Colors.AcidLime
                state.consecutiveStudyMisses > 0 -> M6Colors.SignalAmber
                else -> M6Colors.MutedSilver
            }

            PillarCard(
                index = 0,
                title = "01 / Study Timer",
                badgeText = badgeText,
                badgeColor = badgeColor,
                reduceMotion = state.reduceMotion,
                isActive = state.studyRunning
            ) {
                Text(
                    text = formatHms(state.studyLiveSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (state.studyRunning || isStudyDone) M6Colors.AcidLime else M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TARGET ${formatMinutesCompact(state.studyTargetMinutes)}",
                        style = MonoTabularStyle.copy(fontSize = 12.sp),
                        color = M6Colors.MutedSilver
                    )
                    Text(
                        text = if (isStudyDone) "TARGET CLEARED" else "LEFT ${formatHms(remainingSeconds)}",
                        style = MonoTabularStyle.copy(fontSize = 12.sp),
                        color = if (isStudyDone) M6Colors.AcidLime else M6Colors.BoneText
                    )
                }

                if (state.studyPenaltyMinutes > 0 || state.consecutiveStudyMisses > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.studyPenaltyMinutes > 0) {
                            Text(
                                text = "+${formatMinutesCompact(state.studyPenaltyMinutes)} PENALTY",
                                style = MaterialTheme.typography.labelSmall,
                                color = M6Colors.SignalAmber
                            )
                        }
                        if (state.consecutiveStudyMisses > 0) {
                            val mult = if (state.consecutiveStudyMisses == 1) "1.6x" else "2.2x"
                            Text(
                                text = "MISS STREAK ${state.consecutiveStudyMisses} ($mult)",
                                style = MaterialTheme.typography.labelSmall,
                                color = M6Colors.AlertRed
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GpuProgressBar(
                    progress = progress,
                    fillColor = if (isStudyDone || state.studyRunning) M6Colors.AcidLime else M6Colors.BoneText,
                    reduceMotion = state.reduceMotion
                )
                Spacer(modifier = Modifier.height(12.dp))

                TactilePrimaryButton(
                    text = when {
                        state.studyRunning -> "Pause Study"
                        state.studyLiveSeconds > 0L -> "Resume Study"
                        else -> "Start Study"
                    },
                    onClick = { viewModel.toggleStudy() },
                    reduceMotion = state.reduceMotion,
                    containerColor = if (state.studyRunning) M6Colors.SignalAmber else M6Colors.AcidLime,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Pillar 2: Dedicated 30-Min Walk + Walk-Only Step Counter
        item {
            val walkTargetSeconds = RolloverEngine.WALK_TARGET_MINUTES * 60L
            val isWalkDone = state.walkLiveSeconds >= walkTargetSeconds
            val walkProgress = state.walkLiveSeconds.toFloat() / walkTargetSeconds.toFloat()

            PillarCard(
                index = 1,
                title = "02 / Dedicated Walk (30m)",
                badgeText = when {
                    state.walkRunning -> "WALKING"
                    isWalkDone -> "DONE"
                    else -> "IDLE"
                },
                badgeColor = if (state.walkRunning || isWalkDone) M6Colors.AcidLime else M6Colors.MutedSilver,
                reduceMotion = state.reduceMotion,
                isActive = state.walkRunning
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = formatMsOrHms(state.walkLiveSeconds),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                            color = if (state.walkRunning || isWalkDone) M6Colors.AcidLime else M6Colors.BoneText
                        )
                        Text(
                            text = "GOAL 30m 00s (SESSIONS SUM)",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${state.walkLiveSteps}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
                            color = M6Colors.BoneText
                        )
                        Text(
                            text = "WALK STEPS ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GpuProgressBar(
                    progress = walkProgress,
                    fillColor = if (state.walkRunning || isWalkDone) M6Colors.AcidLime else M6Colors.BoneText,
                    reduceMotion = state.reduceMotion
                )
                Spacer(modifier = Modifier.height(12.dp))

                TactilePrimaryButton(
                    text = if (state.walkRunning) "Stop Walk" else "Start Walk",
                    onClick = {
                        if (!state.walkRunning &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACTIVITY_RECOGNITION
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        } else {
                            viewModel.toggleWalk()
                        }
                    },
                    reduceMotion = state.reduceMotion,
                    containerColor = if (state.walkRunning) M6Colors.AlertRed else M6Colors.BoneText,
                    contentColor = if (state.walkRunning) M6Colors.BoneText else M6Colors.OledBlack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Pillar 3: Strict Phone Usage Limit (2h 30m max, excluding M6)
        item {
            val used = state.screenTimeMinutes
            val limit = RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
            val isOver = used > limit
            val isNear = used >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES && !isOver
            val progress = used.toFloat() / limit.toFloat()

            val statusColor = when {
                !state.hasUsageAccess -> M6Colors.SignalAmber
                isOver -> M6Colors.AlertRed
                isNear -> M6Colors.SignalAmber
                else -> M6Colors.AcidLime
            }
            val badge = when {
                !state.hasUsageAccess -> "GRANT ACCESS"
                isOver -> "LIMIT HIT"
                isNear -> "30M LEFT"
                else -> "UNDER CAP"
            }

            PillarCard(
                index = 2,
                title = "03 / Phone Screen Time",
                badgeText = badge,
                badgeColor = statusColor,
                reduceMotion = state.reduceMotion
            ) {
                if (!state.hasUsageAccess) {
                    Text(
                        text = "Allow Usage Access once so M6 can track phone screen time locally (excluding M6 itself).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TactileOutlinedButton(
                        text = "Grant Usage Access",
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        },
                        reduceMotion = state.reduceMotion,
                        borderColor = M6Colors.SignalAmber,
                        textColor = M6Colors.SignalAmber,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = formatMinutesCompact(used),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                            color = if (isOver) M6Colors.AlertRed else if (isNear) M6Colors.SignalAmber else M6Colors.BoneText
                        )
                        Text(
                            text = "MAX 2h 30m (EX. M6)",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GpuProgressBar(
                        progress = progress,
                        fillColor = statusColor,
                        reduceMotion = state.reduceMotion
                    )
                }
            }
        }

        // Pillar 4: Daily ₹100 Earning Tracker (With Rollover)
        item {
            val isEarningDone = state.earningLoggedInr >= state.earningTargetInr
            val progress = if (state.earningTargetInr > 0) {
                state.earningLoggedInr.toFloat() / state.earningTargetInr.toFloat()
            } else 0f

            val badgeText = when {
                isEarningDone -> "TARGET MET"
                state.earningTargetInr > RolloverEngine.BASE_EARNING_INR -> "ROLLOVER ₹${state.earningTargetInr}"
                else -> "BASE ₹100"
            }

            PillarCard(
                index = 3,
                title = "04 / Daily Earning",
                badgeText = badgeText,
                badgeColor = if (isEarningDone) M6Colors.AcidLime else if (state.earningTargetInr > 100) M6Colors.SignalAmber else M6Colors.MutedSilver,
                reduceMotion = state.reduceMotion
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "₹${state.earningLoggedInr}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                        color = if (isEarningDone) M6Colors.AcidLime else M6Colors.BoneText
                    )
                    Text(
                        text = "TARGET ₹${state.earningTargetInr}",
                        style = MonoTabularStyle.copy(fontSize = 13.sp),
                        color = M6Colors.MutedSilver
                    )
                }
                if (state.todayEarnings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val latest = state.todayEarnings.first()
                    val noteSuffix = if (latest.note.isNotBlank()) " (${latest.note})" else ""
                    Text(
                        text = "Last entry: +₹${latest.amountInr}$noteSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GpuProgressBar(
                    progress = progress,
                    fillColor = if (isEarningDone) M6Colors.AcidLime else M6Colors.BoneText,
                    reduceMotion = state.reduceMotion
                )
                Spacer(modifier = Modifier.height(12.dp))
                TactileOutlinedButton(
                    text = "+ Log ₹ Earning",
                    onClick = { showEarningDialog = true },
                    reduceMotion = state.reduceMotion,
                    borderColor = M6Colors.AcidLime.copy(alpha = 0.6f),
                    textColor = M6Colors.AcidLime,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Pillar 5: Sleep Calculator (Start & Stop, attributes to Wake-Up Day)
        item {
            PillarCard(
                index = 4,
                title = "05 / Sleep Calculator",
                badgeText = when {
                    state.sleepRunning -> "SLEEPING"
                    state.sleepLoggedMinutesToday > 0L -> "LOGGED"
                    else -> "IDLE"
                },
                badgeColor = if (state.sleepRunning || state.sleepLoggedMinutesToday > 0L) M6Colors.AcidLime else M6Colors.MutedSilver,
                reduceMotion = state.reduceMotion,
                isActive = state.sleepRunning
            ) {
                if (state.sleepRunning) {
                    Text(
                        text = formatHms(state.sleepLiveElapsedSeconds),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                        color = M6Colors.AcidLime
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Active sleep session (logs to wake-up day when stopped).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                } else {
                    Text(
                        text = if (state.sleepLoggedMinutesToday > 0L) {
                            formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())
                        } else {
                            "0h 00m"
                        },
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                        color = if (state.sleepLoggedMinutesToday > 0L) M6Colors.BoneText else M6Colors.MutedSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Wake-up day sleep total",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                TactileOutlinedButton(
                    text = if (state.sleepRunning) "Stop Sleep" else "Start Sleep",
                    onClick = { viewModel.toggleSleep() },
                    reduceMotion = state.reduceMotion,
                    borderColor = if (state.sleepRunning) M6Colors.AcidLime else M6Colors.HairlineStrong,
                    textColor = if (state.sleepRunning) M6Colors.AcidLime else M6Colors.BoneText,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEarningDialog) {
        LogEarningDialog(
            onDismiss = { showEarningDialog = false },
            onConfirm = { amount, note ->
                viewModel.logEarning(amount, note)
                showEarningDialog = false
            }
        )
    }
}

@Composable
private fun DashboardHeader(
    dayNumber: Int,
    logicalDate: String,
    completedCount: Int
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "M6",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = M6Colors.BoneText
                )
                Text(
                    text = "$logicalDate  •  4 AM CYCLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = M6Colors.MutedSilver
                )
            }
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, M6Colors.HairlineStrong)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "DAY $dayNumber / ${LogicalDayClock.TOTAL_PROGRAM_DAYS}",
                        style = MonoTabularStyle.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = M6Colors.AcidLime
                    )
                    Text(
                        text = "$completedCount / 5 PILLARS",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GpuProgressBar(
            progress = dayNumber.toFloat() / LogicalDayClock.TOTAL_PROGRAM_DAYS.toFloat(),
            fillColor = M6Colors.AcidLime,
            reduceMotion = false
        )
    }
}

@Composable
private fun LogEarningDialog(
    onDismiss: () -> Unit,
    onConfirm: (amount: Int, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = M6Colors.CardSurface,
        title = {
            Text(
                text = "Log ₹ Earning",
                color = M6Colors.BoneText,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 200, 500).forEach { preset ->
                        TactileOutlinedButton(
                            text = "+₹$preset",
                            onClick = { amountText = preset.toString() },
                            reduceMotion = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M6Colors.AcidLime,
                        unfocusedBorderColor = M6Colors.HairlineStrong,
                        focusedTextColor = M6Colors.BoneText,
                        unfocusedTextColor = M6Colors.BoneText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M6Colors.AcidLime,
                        unfocusedBorderColor = M6Colors.HairlineStrong,
                        focusedTextColor = M6Colors.BoneText,
                        unfocusedTextColor = M6Colors.BoneText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsed = amountText.toIntOrNull() ?: 0
            TextButton(
                onClick = { if (parsed > 0) onConfirm(parsed, noteText) },
                enabled = parsed > 0
            ) {
                Text("SAVE", color = if (parsed > 0) M6Colors.AcidLime else M6Colors.DimSilver)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = M6Colors.MutedSilver)
            }
        }
    )
}

fun formatHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return "%02d:%02d:%02d".format(h, m, s)
}

fun formatMsOrHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    return if (safe >= 3600L) {
        formatHms(safe)
    } else {
        val m = safe / 60L
        val s = safe % 60L
        "%02d:%02d".format(m, s)
    }
}

fun formatMinutesCompact(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return "${h}h ${m.toString().padStart(2, '0')}m"
}
