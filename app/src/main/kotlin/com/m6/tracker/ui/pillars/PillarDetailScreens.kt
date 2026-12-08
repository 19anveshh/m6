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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.m6.tracker.ui.components.Earning3DCoinStage
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.Screen3DGaugeStage
import com.m6.tracker.ui.components.Sleep3DCelestialStage
import com.m6.tracker.ui.components.Study3DGyroStage
import com.m6.tracker.ui.components.TactileOutlinedButton
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.components.Walk3DRadarStage
import com.m6.tracker.ui.components.tactilePress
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
internal fun PillarPageScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    bottomCta: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = M6Colors.BoneText
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
            }
            content()
            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        if (bottomCta != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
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

    PillarPageScaffold(
        title = "Study Focus",
        subtitle = "2h daily min + penalty rollover (12h max)",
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
            ObsidianGlassCard(isActive = state.studyRunning, contentPadding = 10.dp) {
                Study3DGyroStage(
                    progress = progress,
                    isActive = state.studyRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatHms(state.studyLiveSeconds),
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = if (done) M6Colors.EmeraldMint else M6Colors.PureWhite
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
            AdjustSectionCard(
                title = "Add / Subtract Study Time",
                reduceMotion = state.reduceMotion,
                buttons = listOf(
                    AdjustAction("-30m", false) { viewModel.adjustStudy(-30) },
                    AdjustAction("-15m", false) { viewModel.adjustStudy(-15) },
                    AdjustAction("+15m", true) { viewModel.adjustStudy(15) },
                    AdjustAction("+30m", true) { viewModel.adjustStudy(30) }
                )
            )
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text("Rollover breakdown", style = MaterialTheme.typography.titleMedium, color = M6Colors.BoneText)
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow("Base minimum", "2h 00m", M6Colors.BoneText)
                MetricRow(
                    "Penalty carried",
                    if (state.studyPenaltyMinutes > 0) "+${formatMinutesCompact(state.studyPenaltyMinutes)}" else "None",
                    if (state.studyPenaltyMinutes > 0) M6Colors.SignalAmber else M6Colors.EmeraldMint
                )
                MetricRow("Today target", formatMinutesCompact(state.studyTargetMinutes), M6Colors.PureWhite)
                MetricRow(
                    "Miss streak",
                    if (state.consecutiveStudyMisses == 0) "0 (Reset)" else "${state.consecutiveStudyMisses} (${if (state.consecutiveStudyMisses == 1) "1.6x" else "2.2x"})",
                    if (state.consecutiveStudyMisses > 0) M6Colors.AlertRed else M6Colors.EmeraldMint
                )
            }
        }

        item {
            Text("Today's sessions", style = MaterialTheme.typography.titleMedium, color = M6Colors.MutedSilver)
        }

        if (state.todayStudySessions.isEmpty()) {
            item { EmptySessionCard("No study segments recorded yet today.") }
        } else {
            items(state.todayStudySessions, key = { it.id }) { session ->
                val isAdj = session.startTimeMillis == session.endTimeMillis
                val label = if (isAdj) {
                    "Manual adjustment • ${formatTimeOfDay(session.startTimeMillis)}"
                } else {
                    "${formatTimeOfDay(session.startTimeMillis)} – ${formatTimeOfDay(session.endTimeMillis)}"
                }
                val valStr = if (session.durationSeconds >= 0) "+${formatHms(session.durationSeconds)}" else "-${formatHms(-session.durationSeconds)}"
                SessionRowCard(
                    title = label,
                    value = valStr,
                    accent = if (session.durationSeconds >= 0) M6Colors.EmeraldMint else M6Colors.AlertRed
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

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.toggleWalk() }

    PillarPageScaffold(
        title = "Dedicated Walk",
        subtitle = "30m daily goal • Walk-only step tracking",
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
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        item {
            ObsidianGlassCard(isActive = state.walkRunning, contentPadding = 10.dp) {
                Walk3DRadarStage(
                    isWalking = state.walkRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%,d".format(state.walkLiveSteps),
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = M6Colors.CyanAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val walkDone = state.walkLiveSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L
                        Text(
                            text = if (walkDone) "✓ 30:00 Goal Cleared" else "${formatMsOrHms(state.walkLiveSeconds)} / 30:00",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (walkDone) M6Colors.EmeraldMint else M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            AdjustSectionCard(
                title = "Add / Subtract Walk Time & Steps",
                reduceMotion = state.reduceMotion,
                buttons = listOf(
                    AdjustAction("-5m", false) { viewModel.adjustWalk(-5, -500) },
                    AdjustAction("-500 st", false) { viewModel.adjustWalk(0, -500) },
                    AdjustAction("+5m", true) { viewModel.adjustWalk(5, 500) },
                    AdjustAction("+500 st", true) { viewModel.adjustWalk(0, 500) }
                )
            )
        }

        item {
            Text("Today's walk sessions", style = MaterialTheme.typography.titleMedium, color = M6Colors.MutedSilver)
        }

        if (state.todayWalkSessions.isEmpty()) {
            item { EmptySessionCard("No walk sessions yet. Multiple sessions sum toward 30m.") }
        } else {
            items(state.todayWalkSessions, key = { it.id }) { session ->
                val isAdj = session.startTimeMillis == session.endTimeMillis
                val label = if (isAdj) {
                    "Manual adjustment • ${formatTimeOfDay(session.startTimeMillis)}"
                } else {
                    "${formatTimeOfDay(session.startTimeMillis)} – ${formatTimeOfDay(session.endTimeMillis)}"
                }
                val secPrefix = if (session.durationSeconds >= 0) "+" else "-"
                val absSec = kotlin.math.abs(session.durationSeconds)
                SessionRowCard(
                    title = label,
                    value = "$secPrefix${formatMsOrHms(absSec)} • ${session.steps} st",
                    accent = if (session.durationSeconds >= 0 && session.steps >= 0) M6Colors.CyanAccent else M6Colors.AlertRed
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
        !state.hasUsageAccess && used == 0 -> M6Colors.SignalAmber
        used > limit -> M6Colors.AlertRed
        used >= warn -> M6Colors.SignalAmber
        else -> M6Colors.EmeraldMint
    }

    PillarPageScaffold(
        title = "Phone Screen Time",
        subtitle = "Max 3h 00m daily • M6 excluded",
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
            if (!state.hasUsageAccess) {
                ObsidianGlassCard(
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Usage Access missing or revoked",
                                style = MaterialTheme.typography.titleMedium,
                                color = M6Colors.SignalAmber
                            )
                            Text(
                                text = "Tap here to enable Usage Access for automatic tracking.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M6Colors.MutedSilver
                            )
                        }
                        Text(
                            text = "Fix ->",
                            style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = M6Colors.SignalAmber
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 10.dp) {
                Screen3DGaugeStage(
                    usedMinutes = used,
                    limitMinutes = limit,
                    warningMinutes = warn,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatMinutesCompact(used),
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (used > limit) "Over 3h 00m limit" else "of 3h 00m max",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            AdjustSectionCard(
                title = "Add / Subtract Screen Time",
                reduceMotion = state.reduceMotion,
                buttons = listOf(
                    AdjustAction("-30m", false) { viewModel.adjustScreenTime(-30) },
                    AdjustAction("-10m", false) { viewModel.adjustScreenTime(-10) },
                    AdjustAction("+10m", true) { viewModel.adjustScreenTime(10) },
                    AdjustAction("+30m", true) { viewModel.adjustScreenTime(30) }
                )
            )
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text("Rules", style = MaterialTheme.typography.titleMedium, color = M6Colors.BoneText)
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow("Cycle window", "4:00 AM – Now", M6Colors.BoneText)
                MetricRow("M6 excluded", "Yes (never penalized)", M6Colors.EmeraldMint)
                MetricRow("2h 30m warning", if (used >= warn) "Triggered" else "Armed", if (used >= warn) M6Colors.SignalAmber else M6Colors.MutedSilver)
                MetricRow("3h 00m cap", if (used >= limit) "Reached" else "Armed", if (used >= limit) M6Colors.AlertRed else M6Colors.MutedSilver)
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

    PillarPageScaffold(
        title = "Daily Earning (₹)",
        subtitle = "Target ₹${state.earningTargetInr} • Doubles on ₹0 day (₹1,600 cap)",
        onBack = onBack
    ) {
        item {
            ObsidianGlassCard(contentPadding = 10.dp) {
                Earning3DCoinStage(
                    progress = progress,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "₹${state.earningLoggedInr}",
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = if (done) M6Colors.EmeraldMint else M6Colors.PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (done) "✓ Goal ₹${state.earningTargetInr} Done" else "Goal ₹${state.earningTargetInr}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) M6Colors.EmeraldMint else M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            AdjustSectionCard(
                title = "Quick Add (+) or Subtract (−)",
                reduceMotion = state.reduceMotion,
                buttons = listOf(
                    AdjustAction("-₹100", false) { viewModel.logEarning(-100, "Quick deduct") },
                    AdjustAction("-₹50", false) { viewModel.logEarning(-50, "Quick deduct") },
                    AdjustAction("+₹50", true) { viewModel.logEarning(50, "Quick add") },
                    AdjustAction("+₹100", true) { viewModel.logEarning(100, "Quick add") }
                )
            )
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text("Custom Add / Subtract", style = MaterialTheme.typography.titleMedium, color = M6Colors.BoneText)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                    label = { Text("Amount (₹)") },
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
                    label = { Text("Note (optional)") },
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactileOutlinedButton(
                        text = if (parsed > 0) "− Subtract ₹$parsed" else "− Subtract",
                        onClick = {
                            if (parsed > 0) {
                                viewModel.logEarning(-parsed, noteText.ifBlank { "Custom deduct" })
                                amountText = ""
                                noteText = ""
                            }
                        },
                        reduceMotion = state.reduceMotion,
                        borderColor = M6Colors.AlertRed.copy(alpha = 0.6f),
                        textColor = M6Colors.AlertRed,
                        modifier = Modifier.weight(1f)
                    )
                    TactilePrimaryButton(
                        text = if (parsed > 0) "+ Add ₹$parsed" else "+ Add",
                        onClick = {
                            if (parsed > 0) {
                                viewModel.logEarning(parsed, noteText.ifBlank { "Custom add" })
                                amountText = ""
                                noteText = ""
                            }
                        },
                        reduceMotion = state.reduceMotion,
                        containerColor = if (parsed > 0) M6Colors.EmeraldMint else M6Colors.CardElevated,
                        contentColor = if (parsed > 0) M6Colors.OledBlack else M6Colors.DimSilver,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Text("Today's ledger", style = MaterialTheme.typography.titleMedium, color = M6Colors.MutedSilver)
        }

        if (state.todayEarnings.isEmpty()) {
            item { EmptySessionCard("No ₹ entries logged today.") }
        } else {
            items(state.todayEarnings, key = { it.id }) { entry ->
                val isAdd = entry.amountInr >= 0
                val formattedAmt = if (isAdd) "+₹${entry.amountInr}" else "-₹${-entry.amountInr}"
                SessionRowCard(
                    title = entry.note.ifBlank { if (isAdd) "Added" else "Subtracted" },
                    value = "$formattedAmt • ${formatTimeOfDay(entry.timestampMillis)}",
                    accent = if (isAdd) M6Colors.EmeraldMint else M6Colors.AlertRed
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
        subtitle = "6h 00m min • Resets screen at 11:00 AM",
        onBack = onBack,
        bottomCta = {
            TactilePrimaryButton(
                text = if (state.sleepRunning) "Stop Sleep" else "Start Sleep",
                onClick = { viewModel.toggleSleep() },
                reduceMotion = state.reduceMotion,
                containerColor = if (state.sleepRunning) M6Colors.IndigoAccent else M6Colors.PureWhite,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        item {
            ObsidianGlassCard(isActive = state.sleepRunning, contentPadding = 10.dp) {
                Sleep3DCelestialStage(
                    isSleeping = state.sleepRunning,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.sleepRunning) {
                                formatHms(state.sleepLiveElapsedSeconds)
                            } else {
                                formatMinutesCompact(state.sleepDisplayMinutes.toInt())
                            },
                            style = MonoTabularStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                            color = M6Colors.IndigoAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                state.sleepRunning -> "Sleeping now"
                                state.sleepIsAfter11AmReset && state.sleepDisplayMinutes == 0L ->
                                    "Ready for tonight (11 AM reset)"
                                state.sleepIsAfter11AmReset -> "After 11:00 AM session"
                                else -> "Morning sleep total"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text("Sleep cycle status", style = MaterialTheme.typography.titleMedium, color = M6Colors.BoneText)
                Spacer(modifier = Modifier.height(8.dp))
                val sleepGoalMet = state.sleepLoggedMinutesToday >= RolloverEngine.SLEEP_TARGET_MINUTES.toLong()
                MetricRow(
                    "6h 00m minimum",
                    if (sleepGoalMet) "✓ Completed" else "Pending (${formatMinutesCompact((RolloverEngine.SLEEP_TARGET_MINUTES.toLong() - state.sleepLoggedMinutesToday).coerceAtLeast(0L).toInt())} left)",
                    if (sleepGoalMet) M6Colors.EmeraldMint else M6Colors.SignalAmber
                )
                MetricRow(
                    "Active screen cycle",
                    if (state.sleepIsAfter11AmReset) "Post-11:00 AM (Tonight)" else "Morning (Before 11 AM)",
                    M6Colors.BoneText
                )
                MetricRow(
                    "Saved in History today",
                    if (state.sleepLoggedMinutesToday > 0L) formatMinutesCompact(state.sleepLoggedMinutesToday.toInt()) else "None yet",
                    when {
                        sleepGoalMet -> M6Colors.EmeraldMint
                        state.sleepLoggedMinutesToday > 0L -> M6Colors.SignalAmber
                        else -> M6Colors.MutedSilver
                    }
                )
                MetricRow("Display reset time", "11:00 AM daily", M6Colors.IndigoAccent)
            }
        }

        item {
            AdjustSectionCard(
                title = "Add / Subtract Sleep Time",
                reduceMotion = state.reduceMotion,
                buttons = listOf(
                    AdjustAction("-1h", false) { viewModel.adjustSleep(-60) },
                    AdjustAction("-15m", false) { viewModel.adjustSleep(-15) },
                    AdjustAction("+15m", true) { viewModel.adjustSleep(15) },
                    AdjustAction("+1h", true) { viewModel.adjustSleep(60) }
                )
            )
        }

        item {
            Text("Today's sleep logs", style = MaterialTheme.typography.titleMedium, color = M6Colors.MutedSilver)
        }

        if (state.todaySleepSessions.isEmpty()) {
            item { EmptySessionCard("No sleep sessions attributed to today yet.") }
        } else {
            items(state.todaySleepSessions, key = { it.id }) { session ->
                val isAdj = session.sleepStartMillis == session.wakeTimeMillis
                val label = if (isAdj) {
                    "Manual adjustment • ${formatTimeOfDay(session.wakeTimeMillis)}"
                } else {
                    "${formatTimeOfDay(session.sleepStartMillis)} – ${formatTimeOfDay(session.wakeTimeMillis)}"
                }
                val valStr = if (session.durationMinutes >= 0) {
                    "+${formatMinutesCompact(session.durationMinutes.toInt())}"
                } else {
                    "-${formatMinutesCompact((-session.durationMinutes).toInt())}"
                }
                SessionRowCard(
                    title = label,
                    value = valStr,
                    accent = if (session.durationMinutes >= 0) M6Colors.IndigoAccent else M6Colors.AlertRed
                )
            }
        }
    }
}

private data class AdjustAction(
    val label: String,
    val isAdd: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun AdjustSectionCard(
    title: String,
    reduceMotion: Boolean,
    buttons: List<AdjustAction>
) {
    ObsidianGlassCard(contentPadding = 16.dp) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = M6Colors.MutedSilver)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            buttons.forEach { action ->
                val color = if (action.isAdd) M6Colors.EmeraldMint else M6Colors.AlertRed
                val interaction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = action.onClick,
                    interactionSource = interaction,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.03f)
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(interaction, reduceMotion)
                ) {
                    Text(
                        text = action.label,
                        style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = color
                    )
                }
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
