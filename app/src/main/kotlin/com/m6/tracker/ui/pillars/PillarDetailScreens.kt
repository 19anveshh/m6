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
import androidx.compose.material3.IconButton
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
import com.m6.tracker.ui.components.KineticTelemetryRing
import com.m6.tracker.ui.components.ScreenTimeGaugeCanvas
import com.m6.tracker.ui.components.SleepDialCanvas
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
    subtitle: String,
    accent: Color,
    onBack: () -> Unit,
    bottomCta: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = M6Colors.BoneText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = M6Colors.BoneText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )

        if (bottomCta != null) {
            Surface(
                color = M6Colors.OledBlack,
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    bottomCta()
                }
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
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.SolarOrange

    PillarPageScaffold(
        title = "01 / Study Focus",
        subtitle = if (done) "TARGET CLEARED" else if (state.studyRunning) "TIMER RUNNING" else "6H DAILY + ROLLOVER",
        accent = accent,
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
                containerColor = if (state.studyRunning) M6Colors.SignalAmber else M6Colors.SolarOrange,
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
                KineticTelemetryRing(
                    progress = progress,
                    accentColor = accent,
                    isActive = state.studyRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatHms(state.studyLiveSeconds),
                            style = MonoTabularStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                            color = if (state.studyRunning || done) accent else M6Colors.BoneText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (done) "DONE" else "LEFT ${formatHms(remainingSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ROLLOVER & PENALTY MATH",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                    MetricRow("Base Daily Target", "6h 00m", M6Colors.BoneText)
                    MetricRow(
                        "Carried Penalty",
                        if (state.studyPenaltyMinutes > 0) "+${formatMinutesCompact(state.studyPenaltyMinutes)}" else "0h 00m",
                        if (state.studyPenaltyMinutes > 0) M6Colors.SignalAmber else M6Colors.EmeraldMint
                    )
                    MetricRow(
                        "Today Cap Target (Max 12h)",
                        formatMinutesCompact(state.studyTargetMinutes),
                        accent
                    )
                    MetricRow(
                        "Consecutive Miss Streak",
                        if (state.consecutiveStudyMisses == 0) "0 (Reset)" else "${state.consecutiveStudyMisses} (${if (state.consecutiveStudyMisses == 1) "1.6x" else "2.2x"})",
                        if (state.consecutiveStudyMisses > 0) M6Colors.AlertRed else M6Colors.EmeraldMint
                    )
                }
            }
        }

        item {
            Text(
                text = "TODAY STUDY SESSIONS",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayStudySessions.isEmpty()) {
            item { EmptySessionCard("No completed study segments yet today.") }
        } else {
            items(state.todayStudySessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.startTimeMillis)} -> ${formatTimeOfDay(session.endTimeMillis)}",
                    value = formatHms(session.durationSeconds),
                    accent = M6Colors.SolarOrange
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
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.ElectricCyan

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.toggleWalk() }

    PillarPageScaffold(
        title = "02 / Dedicated Walk",
        subtitle = if (state.walkRunning) "ACTIVE WALK + STEP SENSOR ON" else "30M GOAL • WALK STEPS ONLY",
        accent = accent,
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
                containerColor = if (state.walkRunning) M6Colors.AlertRed else M6Colors.ElectricCyan,
                contentColor = if (state.walkRunning) M6Colors.BoneText else M6Colors.OledBlack,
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
                KineticTelemetryRing(
                    progress = progress,
                    accentColor = accent,
                    isActive = state.walkRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatMsOrHms(state.walkLiveSeconds),
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                            color = if (state.walkRunning || done) accent else M6Colors.BoneText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.walkLiveSteps} STEPS",
                            style = MonoTabularStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = M6Colors.BoneText
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LIVE STEP CADENCE WAVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                        Text(
                            text = if (state.walkRunning) "SENSOR ACTIVE" else "SENSOR OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.walkRunning) M6Colors.ElectricCyan else M6Colors.DimSilver
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    WalkPulseWaveCanvas(
                        isWalking = state.walkRunning,
                        reduceMotion = state.reduceMotion
                    )
                }
            }
        }

        item {
            Text(
                text = "TODAY WALK SESSIONS",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayWalkSessions.isEmpty()) {
            item { EmptySessionCard("No completed walk sessions yet. Multiple sessions sum toward 30m.") }
        } else {
            items(state.todayWalkSessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.startTimeMillis)} -> ${formatTimeOfDay(session.endTimeMillis)}",
                    value = "${formatMsOrHms(session.durationSeconds)} • ${session.steps} steps",
                    accent = M6Colors.ElectricCyan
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
        else -> M6Colors.EmeraldMint
    }

    PillarPageScaffold(
        title = "03 / Phone Screen Time",
        subtitle = "STRICT 2H 30M CAP • EXCLUDING M6",
        accent = accent,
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
                    text = "Refresh Screen Usage",
                    onClick = { viewModel.refreshScreenTime() },
                    reduceMotion = state.reduceMotion,
                    borderColor = accent,
                    textColor = accent,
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
                ScreenTimeGaugeCanvas(
                    usedMinutes = used,
                    limitMinutes = limit,
                    warningMinutes = warn,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.hasUsageAccess) formatMinutesCompact(used) else "--h --m",
                            style = MonoTabularStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (used > limit) "LIMIT EXCEEDED" else "OF 2h 30m MAX",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "THRESHOLD RULES",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                    MetricRow("Cycle Window", "4:00 AM -> Now", M6Colors.BoneText)
                    MetricRow("M6 App Exclusion", "Active (Never Penalized)", M6Colors.EmeraldMint)
                    MetricRow("2h 00m Alert (30m Left)", if (used >= warn) "TRIGGERED" else "ARMED", if (used >= warn) M6Colors.SignalAmber else M6Colors.MutedSilver)
                    MetricRow("2h 30m Hard Limit", if (used >= limit) "HIT" else "ARMED", if (used >= limit) M6Colors.AlertRed else M6Colors.MutedSilver)
                }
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
    val accent = if (done) M6Colors.EmeraldMint else M6Colors.SolarOrange

    PillarPageScaffold(
        title = "04 / Daily Earning (₹)",
        subtitle = if (done) "TARGET CLEARED" else "TARGET ₹${state.earningTargetInr} • MAX ₹1,600",
        accent = accent,
        onBack = onBack
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KineticTelemetryRing(
                    progress = progress,
                    accentColor = accent,
                    isActive = false,
                    reduceMotion = state.reduceMotion,
                    size = 210.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "₹${state.earningLoggedInr}",
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = "OF ₹${state.earningTargetInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        // Rollover Ladder
        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "DOUBLING LADDER (MISS ₹0 -> 2X)",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(100, 200, 400, 800, 1600).forEach { tier ->
                            val isCurrent = state.earningTargetInr == tier
                            Surface(
                                color = if (isCurrent) M6Colors.SolarOrange.copy(alpha = 0.2f) else M6Colors.CardElevated,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (isCurrent) M6Colors.SolarOrange else M6Colors.Hairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "₹$tier",
                                    style = MonoTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (isCurrent) M6Colors.SolarOrange else M6Colors.MutedSilver,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Log Pad
        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LOG ₹ EARNING",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 100, 200, 500).forEach { preset ->
                            TactileOutlinedButton(
                                text = "+₹$preset",
                                onClick = { viewModel.logEarning(preset, "Quick add") },
                                reduceMotion = state.reduceMotion,
                                borderColor = M6Colors.EmeraldMint.copy(alpha = 0.5f),
                                textColor = M6Colors.EmeraldMint,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                        label = { Text("Custom amount (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = M6Colors.SolarOrange,
                            unfocusedBorderColor = M6Colors.HairlineStrong,
                            focusedTextColor = M6Colors.BoneText,
                            unfocusedTextColor = M6Colors.BoneText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Source / note (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = M6Colors.SolarOrange,
                            unfocusedBorderColor = M6Colors.HairlineStrong,
                            focusedTextColor = M6Colors.BoneText,
                            unfocusedTextColor = M6Colors.BoneText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val parsed = amountText.toIntOrNull() ?: 0
                    TactilePrimaryButton(
                        text = if (parsed > 0) "Add ₹$parsed" else "Enter Amount",
                        onClick = {
                            if (parsed > 0) {
                                viewModel.logEarning(parsed, noteText)
                                amountText = ""
                                noteText = ""
                            }
                        },
                        reduceMotion = state.reduceMotion,
                        containerColor = if (parsed > 0) M6Colors.EmeraldMint else M6Colors.CardElevated,
                        contentColor = if (parsed > 0) M6Colors.OledBlack else M6Colors.DimSilver,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Text(
                text = "TODAY EARNING LEDGER",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todayEarnings.isEmpty()) {
            item { EmptySessionCard("No ₹ earnings logged yet today.") }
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
        title = "05 / Sleep Calculator",
        subtitle = if (state.sleepRunning) "SLEEPING NOW • LOGS TO WAKE DAY" else "START & STOP SLEEP",
        accent = M6Colors.NightIndigo,
        onBack = onBack,
        bottomCta = {
            TactilePrimaryButton(
                text = if (state.sleepRunning) "Stop Sleep & Log" else "Start Sleep",
                onClick = { viewModel.toggleSleep() },
                reduceMotion = state.reduceMotion,
                containerColor = M6Colors.NightIndigo,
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
                SleepDialCanvas(
                    isSleeping = state.sleepRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.sleepRunning) {
                                formatHms(state.sleepLiveElapsedSeconds)
                            } else {
                                formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())
                            },
                            style = MonoTabularStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                            color = if (state.sleepRunning) M6Colors.NightIndigo else M6Colors.BoneText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.sleepRunning) "SLEEPING" else "WAKE-UP LOGGED",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "TODAY SLEEP SESSIONS",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )
        }

        if (state.todaySleepSessions.isEmpty()) {
            item { EmptySessionCard("No sleep sessions attributed to today yet.") }
        } else {
            items(state.todaySleepSessions, key = { it.id }) { session ->
                SessionRowCard(
                    title = "${formatTimeOfDay(session.sleepStartMillis)} -> ${formatTimeOfDay(session.wakeTimeMillis)}",
                    value = formatMinutesCompact(session.durationMinutes.toInt()),
                    accent = M6Colors.NightIndigo
                )
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
    Surface(
        color = M6Colors.CardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, M6Colors.Hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = M6Colors.MutedSilver,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun SessionRowCard(title: String, value: String, accent: Color) {
    Surface(
        color = M6Colors.CardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, M6Colors.Hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = M6Colors.BoneText)
            Text(
                value,
                style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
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
