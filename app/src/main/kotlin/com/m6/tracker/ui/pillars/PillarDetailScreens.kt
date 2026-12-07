package com.m6.tracker.ui.pillars

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.GlassArcRing
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.TactileOutlinedButton
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.components.WalkPulseWaveCanvas
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.dashboard.formatHms
import com.m6.tracker.ui.dashboard.formatMinutesCompact
import com.m6.tracker.ui.dashboard.formatMsOrHms
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun PillarPageScaffold(
    title: String,
    dayLabel: String,
    onBack: () -> Unit,
    bottomCta: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = M6Colors.BoneText
                    )
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.labelMedium,
                        color = M6Colors.BoneText
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = M6Colors.BoneText
            )

            Text(
                text = dayLabel,
                style = MonoTabularStyle.copy(fontSize = 12.sp),
                color = M6Colors.MutedSilver
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )

        if (bottomCta != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                bottomCta()
            }
        }
    }
}

@Composable
fun StudyDetailScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val targetSec = state.studyTargetMinutes * 60L
    val remainingSec = (targetSec - state.studyLiveSeconds).coerceAtLeast(0L)
    val done = remainingSec == 0L
    val progress = if (targetSec > 0L) state.studyLiveSeconds.toFloat() / targetSec.toFloat() else 0f
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.PureWhite

    PillarPageScaffold(
        title = "Study Focus",
        dayLabel = "Day ${state.dayNumber}",
        onBack = onBack,
        bottomCta = {
            TactilePrimaryButton(
                text = when {
                    state.studyRunning -> "Pause Study"
                    state.studyLiveSeconds > 0L -> "Resume Study"
                    else -> "Start Study"
                },
                onClick = { viewModel.toggleStudy() },
                reduceMotion = state.reduceMotion,
                containerColor = if (state.studyRunning) M6Colors.SignalAmber else M6Colors.PureWhite,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassArcRing(
                    progress = progress,
                    arcColor = accent,
                    isActive = state.studyRunning,
                    reduceMotion = state.reduceMotion,
                    size = 224.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatHms(state.studyLiveSeconds),
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (done) "Target cleared" else "Left ${formatHms(remainingSec)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text(
                    text = "Rollover breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow("Base daily goal", "6h 00m", M6Colors.BoneText)
                MetricRow(
                    "Penalty carried",
                    if (state.studyPenaltyMinutes > 0) "+${formatMinutesCompact(state.studyPenaltyMinutes)}" else "None",
                    if (state.studyPenaltyMinutes > 0) M6Colors.SignalAmber else M6Colors.EmeraldMint
                )
                MetricRow("Today cap (max 12h)", formatMinutesCompact(state.studyTargetMinutes), accent)
                MetricRow(
                    "Miss streak",
                    if (state.consecutiveStudyMisses == 0) "0 (Reset)" else "${state.consecutiveStudyMisses} (${if (state.consecutiveStudyMisses == 1) "1.6x" else "2.2x"})",
                    if (state.consecutiveStudyMisses > 0) M6Colors.AlertRed else M6Colors.EmeraldMint
                )
            }
        }

        item {
            Text(
                text = "Today's sessions",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayStudySessions.isEmpty()) {
            item { EmptySessionCard("No completed study segments yet today.") }
        } else {
            items(state.todayStudySessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.startTimeMillis)} – ${formatTimeOfDay(session.endTimeMillis)}",
                    value = formatHms(session.durationSeconds),
                    accent = M6Colors.PureWhite
                )
            }
        }
    }
}

@Composable
fun WalkDetailScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val walkTargetSec = RolloverEngine.WALK_TARGET_MINUTES * 60L
    val done = state.walkLiveSeconds >= walkTargetSec
    val progress = state.walkLiveSeconds.toFloat() / walkTargetSec.toFloat()
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.PureWhite

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.toggleWalk() }

    PillarPageScaffold(
        title = "Dedicated Walk",
        dayLabel = "Day ${state.dayNumber}",
        onBack = onBack,
        bottomCta = {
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
                containerColor = if (state.walkRunning) M6Colors.AlertRed else M6Colors.PureWhite,
                contentColor = M6Colors.OledBlack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassArcRing(
                    progress = progress,
                    arcColor = accent,
                    isActive = state.walkRunning,
                    reduceMotion = state.reduceMotion,
                    size = 224.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%,d".format(state.walkLiveSteps),
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatMsOrHms(state.walkLiveSeconds)} / 30m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Step sensor", style = MaterialTheme.typography.bodyMedium, color = M6Colors.MutedSilver)
                    Text(
                        text = if (state.walkRunning) "Active walk only" else "Paused (no background steps)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.walkRunning) M6Colors.EmeraldMint else M6Colors.MutedSilver
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                WalkPulseWaveCanvas(
                    isWalking = state.walkRunning,
                    reduceMotion = state.reduceMotion
                )
            }
        }

        item {
            Text(
                text = "Today's walk sessions",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayWalkSessions.isEmpty()) {
            item { EmptySessionCard("No completed walk sessions yet. Multiple sessions add up toward 30m.") }
        } else {
            items(state.todayWalkSessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.startTimeMillis)} – ${formatTimeOfDay(session.endTimeMillis)}",
                    value = "${formatMsOrHms(session.durationSeconds)} • %,d steps".format(session.steps),
                    accent = M6Colors.PureWhite
                )
            }
        }
    }
}

@Composable
fun ScreenTimeDetailScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val used = state.screenTimeMinutes
    val limit = RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
    val warn = RolloverEngine.SCREEN_TIME_WARNING_MINUTES

    val accent = when {
        !state.hasUsageAccess -> M6Colors.SignalAmber
        used > limit -> M6Colors.AlertRed
        used >= warn -> M6Colors.SignalAmber
        else -> M6Colors.PureWhite
    }

    PillarPageScaffold(
        title = "Screen Time",
        dayLabel = "Day ${state.dayNumber}",
        onBack = onBack,
        bottomCta = {
            if (!state.hasUsageAccess) {
                TactilePrimaryButton(
                    text = "Grant Usage Access",
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    reduceMotion = state.reduceMotion,
                    containerColor = M6Colors.SignalAmber,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                TactileOutlinedButton(
                    text = "Refresh Usage",
                    onClick = { viewModel.refreshScreenTime() },
                    reduceMotion = state.reduceMotion,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassArcRing(
                    progress = used.toFloat() / limit.toFloat(),
                    arcColor = accent,
                    isActive = false,
                    reduceMotion = state.reduceMotion,
                    size = 224.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.hasUsageAccess) formatMinutesCompact(used) else "--h --m",
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (used > limit) "Over 2h 30m limit" else "of 2h 30m max",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text("Rules", style = MaterialTheme.typography.titleMedium, color = M6Colors.BoneText)
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow("Cycle window", "4:00 AM – Now", M6Colors.BoneText)
                MetricRow("M6 excluded", "Yes (never counted)", M6Colors.EmeraldMint)
                MetricRow("2h 00m alert", if (used >= warn) "Triggered" else "Armed", if (used >= warn) M6Colors.SignalAmber else M6Colors.MutedSilver)
                MetricRow("2h 30m cap", if (used >= limit) "Reached" else "Armed", if (used >= limit) M6Colors.AlertRed else M6Colors.MutedSilver)
            }
        }
    }
}

@Composable
fun EarningDetailScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val done = state.earningLoggedInr >= state.earningTargetInr
    val progress = state.earningLoggedInr.toFloat() / state.earningTargetInr.coerceAtLeast(1).toFloat()
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.PureWhite

    PillarPageScaffold(
        title = "Daily Earning",
        dayLabel = "Day ${state.dayNumber}",
        onBack = onBack
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassArcRing(
                    progress = progress,
                    arcColor = accent,
                    isActive = false,
                    reduceMotion = state.reduceMotion,
                    size = 216.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "₹${state.earningLoggedInr}",
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        Text(
                            text = "Goal ₹${state.earningTargetInr}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text(
                    text = "Quick add ₹",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50, 100, 200, 500).forEach { preset ->
                        TactileOutlinedButton(
                            text = "+₹$preset",
                            onClick = { viewModel.logEarning(preset, "Quick add") },
                            reduceMotion = state.reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                    label = { Text("Custom amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M6Colors.PureWhite,
                        unfocusedBorderColor = M6Colors.HairlineStrong,
                        focusedTextColor = M6Colors.BoneText,
                        unfocusedTextColor = M6Colors.BoneText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Source / note (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M6Colors.PureWhite,
                        unfocusedBorderColor = M6Colors.HairlineStrong,
                        focusedTextColor = M6Colors.BoneText,
                        unfocusedTextColor = M6Colors.BoneText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                val parsed = amountText.toIntOrNull() ?: 0
                TactilePrimaryButton(
                    text = if (parsed > 0) "Save ₹$parsed" else "Enter Amount",
                    onClick = {
                        if (parsed > 0) {
                            viewModel.logEarning(parsed, noteText)
                            amountText = ""
                            noteText = ""
                        }
                    },
                    reduceMotion = state.reduceMotion,
                    containerColor = if (parsed > 0) M6Colors.PureWhite else M6Colors.CardElevated,
                    contentColor = if (parsed > 0) M6Colors.OledBlack else M6Colors.DimSilver,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text(
                text = "Today's ledger",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayEarnings.isEmpty()) {
            item { EmptySessionCard("No earnings logged yet today.") }
        } else {
            items(state.todayEarnings, key = { it.id }) { entry ->
                SessionRowCard(
                    title = entry.note.ifBlank { "Earning entry" },
                    value = "+₹${entry.amountInr} • ${formatTimeOfDay(entry.timestampMillis)}",
                    accent = M6Colors.EmeraldMint
                )
            }
        }
    }
}

@Composable
fun SleepDetailScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    PillarPageScaffold(
        title = "Sleep",
        dayLabel = "Day ${state.dayNumber}",
        onBack = onBack,
        bottomCta = {
            TactilePrimaryButton(
                text = if (state.sleepRunning) "Stop Sleep" else "Start Sleep",
                onClick = { viewModel.toggleSleep() },
                reduceMotion = state.reduceMotion,
                containerColor = M6Colors.PureWhite,
                contentColor = M6Colors.OledBlack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassArcRing(
                    progress = if (state.sleepRunning) 0.65f else state.sleepLoggedMinutesToday.toFloat() / 480f,
                    arcColor = M6Colors.PureWhite,
                    isActive = state.sleepRunning,
                    reduceMotion = state.reduceMotion,
                    size = 220.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.sleepRunning) {
                                formatHms(state.sleepLiveElapsedSeconds)
                            } else {
                                formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())
                            },
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold),
                            color = M6Colors.PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.sleepRunning) "Sleeping now" else "Wake-up day total",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Today's sleep logs",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todaySleepSessions.isEmpty()) {
            item { EmptySessionCard("No sleep sessions logged for today yet.") }
        } else {
            items(state.todaySleepSessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.sleepStartMillis)} – ${formatTimeOfDay(session.wakeTimeMillis)}",
                    value = formatMinutesCompact(session.durationMinutes.toInt()),
                    accent = M6Colors.PureWhite
                )
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = M6Colors.MutedSilver)
        Text(
            value,
            style = MonoTabularStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
private fun EmptySessionCard(message: String) {
    ObsidianGlassCard(contentPadding = 16.dp) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = M6Colors.MutedSilver
        )
    }
}

@Composable
private fun SessionRowCard(title: String, value: String, accent: Color) {
    ObsidianGlassCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = M6Colors.BoneText)
            Text(
                value,
                style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
    }
}

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")

private fun formatTimeOfDay(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(timeFormatter)
}
