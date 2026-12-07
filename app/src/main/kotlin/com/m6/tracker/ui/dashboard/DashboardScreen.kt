package com.m6.tracker.ui.dashboard

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.ActiveBeaconDot
import com.m6.tracker.ui.components.GpuProgressBar
import com.m6.tracker.ui.components.MissionHubRing
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.components.isSystemReducedMotion
import com.m6.tracker.ui.components.staggeredEntrance
import com.m6.tracker.ui.components.tactilePress
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle

enum class PillarDestination {
    STUDY,
    WALK,
    SCREEN_TIME,
    EARNING,
    SLEEP
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenPillar: (PillarDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val skipMotion = state.reduceMotion || isSystemReducedMotion(context)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshScreenTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val studyDone = state.studyLiveSeconds >= state.studyTargetMinutes * 60L
    val walkDone = state.walkLiveSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L
    val screenOk = state.hasUsageAccess && state.screenTimeMinutes <= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
    val earningDone = state.earningLoggedInr >= state.earningTargetInr
    val sleepDone = state.sleepLoggedMinutesToday > 0L

    val completedCount = remember(studyDone, walkDone, screenOk, earningDone, sleepDone) {
        listOf(studyDone, walkDone, screenOk, earningDone, sleepDone).count { it }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Mission Control Card
        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(index = 0, reduceMotion = state.reduceMotion)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "M6 // MISSION HUB",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.SolarOrange,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "DAY ${state.dayNumber} OF ${LogicalDayClock.TOTAL_PROGRAM_DAYS}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = M6Colors.BoneText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.logicalDate}  •  4 AM CYCLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$completedCount / 5 PILLARS CLEARED",
                            style = MonoTabularStyle.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (completedCount == 5) M6Colors.EmeraldMint else M6Colors.BoneText
                        )
                    }

                    MissionHubRing(
                        studyDone = studyDone,
                        walkDone = walkDone,
                        screenOk = screenOk,
                        earningDone = earningDone,
                        sleepDone = sleepDone,
                        reduceMotion = state.reduceMotion,
                        size = 104.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$completedCount/5",
                                style = MonoTabularStyle.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = M6Colors.BoneText
                            )
                            Text(
                                text = "TODAY",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = M6Colors.MutedSilver
                            )
                        }
                    }
                }
            }
        }

        // Full-width Bento Hero: 01 Study Timer
        item {
            val targetSec = state.studyTargetMinutes * 60L
            val progress = if (targetSec > 0L) state.studyLiveSeconds.toFloat() / targetSec.toFloat() else 0f
            val studyColor = if (studyDone) M6Colors.EmeraldMint else M6Colors.SolarOrange
            val interaction = remember { MutableInteractionSource() }

            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (state.studyRunning) M6Colors.SolarOrange.copy(alpha = 0.75f) else M6Colors.Hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(index = 1, reduceMotion = state.reduceMotion)
                    .tactilePress(interaction, state.reduceMotion)
                    .clickable(interactionSource = interaction, indication = null) {
                        onOpenPillar(PillarDestination.STUDY)
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.studyRunning) {
                                ActiveBeaconDot(color = M6Colors.SolarOrange, skipMotion = skipMotion)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = studyColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "01 / STUDY FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = M6Colors.MutedSilver
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    studyDone -> "CLEARED"
                                    state.studyRunning -> "ACTIVE"
                                    state.studyLiveSeconds > 0L -> "PAUSED"
                                    else -> "OPEN"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = studyColor
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Open Study Page",
                                tint = studyColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = formatHms(state.studyLiveSeconds),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (state.studyRunning || studyDone) studyColor else M6Colors.BoneText
                            )
                            val penaltySuffix = if (state.studyPenaltyMinutes > 0) {
                                " (+${formatMinutesCompact(state.studyPenaltyMinutes)})"
                            } else ""
                            Text(
                                text = "TARGET ${formatMinutesCompact(state.studyTargetMinutes)}$penaltySuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.studyPenaltyMinutes > 0) M6Colors.SignalAmber else M6Colors.MutedSilver
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    GpuProgressBar(
                        progress = progress,
                        fillColor = studyColor,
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
                        containerColor = if (state.studyRunning) M6Colors.SignalAmber else M6Colors.SolarOrange,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Bento Row 1: 02 Walk + 03 Screen Time
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoPillarTile(
                    index = 2,
                    code = "02 / WALK",
                    icon = Icons.Outlined.DirectionsWalk,
                    accent = if (walkDone) M6Colors.EmeraldMint else M6Colors.ElectricCyan,
                    primaryValue = formatMsOrHms(state.walkLiveSeconds),
                    secondaryLabel = "${state.walkLiveSteps} steps • /30m",
                    progress = state.walkLiveSeconds.toFloat() / (RolloverEngine.WALK_TARGET_MINUTES * 60f),
                    isActive = state.walkRunning,
                    statusLabel = if (state.walkRunning) "WALKING" else if (walkDone) "DONE" else "OPEN",
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.WALK) },
                    modifier = Modifier.weight(1f)
                )

                val screenUsed = state.screenTimeMinutes
                val screenLimit = RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
                val screenAccent = when {
                    !state.hasUsageAccess -> M6Colors.SignalAmber
                    screenUsed > screenLimit -> M6Colors.AlertRed
                    screenUsed >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES -> M6Colors.SignalAmber
                    else -> M6Colors.EmeraldMint
                }
                BentoPillarTile(
                    index = 3,
                    code = "03 / SCREEN",
                    icon = Icons.Outlined.PhoneAndroid,
                    accent = screenAccent,
                    primaryValue = if (state.hasUsageAccess) formatMinutesCompact(screenUsed) else "SETUP",
                    secondaryLabel = if (state.hasUsageAccess) "Max 2h 30m" else "Tap to grant",
                    progress = if (state.hasUsageAccess) screenUsed.toFloat() / screenLimit.toFloat() else 0f,
                    isActive = false,
                    statusLabel = when {
                        !state.hasUsageAccess -> "GRANT"
                        screenUsed > screenLimit -> "OVER"
                        screenUsed >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES -> "30M"
                        else -> "SAFE"
                    },
                    reduceMotion = state.reduceMotion,
                    onClick = {
                        if (!state.hasUsageAccess) {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        } else {
                            onOpenPillar(PillarDestination.SCREEN_TIME)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Bento Row 2: 04 Earning + 05 Sleep
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val earnAccent = if (earningDone) M6Colors.EmeraldMint else if (state.earningTargetInr > 100) M6Colors.SignalAmber else M6Colors.BoneText
                BentoPillarTile(
                    index = 4,
                    code = "04 / EARN",
                    icon = Icons.Outlined.CurrencyRupee,
                    accent = if (earningDone) M6Colors.EmeraldMint else M6Colors.SolarOrange,
                    primaryValue = "₹${state.earningLoggedInr}",
                    secondaryLabel = "Target ₹${state.earningTargetInr}",
                    progress = state.earningLoggedInr.toFloat() / state.earningTargetInr.coerceAtLeast(1).toFloat(),
                    isActive = false,
                    statusLabel = if (earningDone) "MET" else if (state.earningTargetInr > 100) "2X" else "LOG",
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.EARNING) },
                    modifier = Modifier.weight(1f)
                )

                BentoPillarTile(
                    index = 5,
                    code = "05 / SLEEP",
                    icon = Icons.Outlined.Bedtime,
                    accent = if (sleepDone || state.sleepRunning) M6Colors.NightIndigo else M6Colors.MutedSilver,
                    primaryValue = if (state.sleepRunning) {
                        formatMsOrHms(state.sleepLiveElapsedSeconds)
                    } else if (state.sleepLoggedMinutesToday > 0L) {
                        formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())
                    } else {
                        "0h 00m"
                    },
                    secondaryLabel = if (state.sleepRunning) "Sleeping now" else "Wake-up log",
                    progress = if (state.sleepLoggedMinutesToday > 0L) {
                        state.sleepLoggedMinutesToday.toFloat() / 480f
                    } else 0f,
                    isActive = state.sleepRunning,
                    statusLabel = if (state.sleepRunning) "ACTIVE" else if (sleepDone) "LOGGED" else "OPEN",
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.SLEEP) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun BentoPillarTile(
    index: Int,
    code: String,
    icon: ImageVector,
    accent: Color,
    primaryValue: String,
    secondaryLabel: String,
    progress: Float,
    isActive: Boolean,
    statusLabel: String,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        color = M6Colors.CardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isActive) accent.copy(alpha = 0.75f) else M6Colors.Hairline
        ),
        modifier = modifier
            .staggeredEntrance(index = index, reduceMotion = reduceMotion)
            .tactilePress(interaction, reduceMotion)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isActive) {
                        ActiveBeaconDot(color = accent, skipMotion = skipMotion)
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = code,
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = primaryValue,
                style = MonoTabularStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = if (isActive) accent else M6Colors.BoneText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )

            Spacer(modifier = Modifier.height(12.dp))
            GpuProgressBar(
                progress = progress,
                fillColor = accent,
                reduceMotion = reduceMotion
            )
        }
    }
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
