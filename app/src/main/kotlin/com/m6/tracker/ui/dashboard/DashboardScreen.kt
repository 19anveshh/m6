package com.m6.tracker.ui.dashboard

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LogicalDayClock
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.ActiveBeaconDot
import com.m6.tracker.ui.components.GlassArcRing
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.OrbProgressTrack
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.components.isSystemReducedMotion
import com.m6.tracker.ui.components.staggeredEntrance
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
    val earningDone = state.earningLoggedInr >= state.earningTargetInr
    val sleepDone = state.sleepLoggedMinutesToday > 0L

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Video-Style Header: M6 + DAY X / 180
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .staggeredEntrance(index = 0, reduceMotion = state.reduceMotion),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "M6",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = M6Colors.BoneText
                )

                Surface(
                    color = M6Colors.CardSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, M6Colors.Hairline)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("DAY ${state.dayNumber} ")
                            withStyle(SpanStyle(color = M6Colors.MutedSilver, fontWeight = FontWeight.Normal)) {
                                append("/ ${LogicalDayClock.TOTAL_PROGRAM_DAYS}")
                            }
                        },
                        style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = M6Colors.BoneText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Video-Style Study Hero Card
        item {
            val targetSec = state.studyTargetMinutes * 60L
            val progress = if (targetSec > 0L) state.studyLiveSeconds.toFloat() / targetSec.toFloat() else 0f

            ObsidianGlassCard(
                isActive = state.studyRunning,
                reduceMotion = state.reduceMotion,
                onClick = { onOpenPillar(PillarDestination.STUDY) },
                contentPadding = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(index = 1, reduceMotion = state.reduceMotion)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatHms(state.studyLiveSeconds),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 44.sp,
                            letterSpacing = 1.sp
                        ),
                        color = if (studyDone) M6Colors.EmeraldMint else M6Colors.PureWhite
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OrbProgressTrack(
                        progress = progress,
                        reduceMotion = state.reduceMotion,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val penaltyNote = if (state.studyPenaltyMinutes > 0) {
                        " (+${formatMinutesCompact(state.studyPenaltyMinutes)} penalty)"
                    } else ""
                    Text(
                        text = "Target ${formatMinutesCompact(state.studyTargetMinutes)}$penaltyNote",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.studyPenaltyMinutes > 0) M6Colors.SignalAmber else M6Colors.MutedSilver
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    TactilePrimaryButton(
                        text = when {
                            state.studyRunning -> "PAUSE"
                            state.studyLiveSeconds > 0L -> "RESUME"
                            else -> "START"
                        },
                        onClick = { viewModel.toggleStudy() },
                        reduceMotion = state.reduceMotion,
                        containerColor = if (state.studyRunning) M6Colors.SignalAmber else M6Colors.PureWhite,
                        contentColor = M6Colors.OledBlack
                    )
                }
            }
        }

        // 2x2 Bento Arc Row 1: Walk + Screen Time
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoArcTile(
                    index = 2,
                    label = "Walk",
                    progress = state.walkLiveSeconds.toFloat() / (RolloverEngine.WALK_TARGET_MINUTES * 60f),
                    arcColor = if (walkDone) M6Colors.EmeraldMint else M6Colors.PureWhite,
                    centerPrimary = "%,d".format(state.walkLiveSteps),
                    centerSecondary = "${formatMsOrHms(state.walkLiveSeconds)} / 30m",
                    isActive = state.walkRunning,
                    skipMotion = skipMotion,
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.WALK) },
                    modifier = Modifier.weight(1f)
                )

                val screenUsed = state.screenTimeMinutes
                val screenLimit = RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
                val screenColor = when {
                    !state.hasUsageAccess -> M6Colors.SignalAmber
                    screenUsed > screenLimit -> M6Colors.AlertRed
                    screenUsed >= RolloverEngine.SCREEN_TIME_WARNING_MINUTES -> M6Colors.SignalAmber
                    else -> M6Colors.PureWhite
                }
                BentoArcTile(
                    index = 3,
                    label = "Screen Time",
                    progress = if (state.hasUsageAccess) screenUsed.toFloat() / screenLimit.toFloat() else 0.15f,
                    arcColor = screenColor,
                    centerPrimary = if (state.hasUsageAccess) formatMinutesCompact(screenUsed) else "Allow",
                    centerSecondary = if (state.hasUsageAccess) "max 2h 30m" else "Usage Access",
                    isActive = false,
                    skipMotion = skipMotion,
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

        // 2x2 Bento Arc Row 2: Daily Earning + Sleep
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val earnColor = when {
                    earningDone -> M6Colors.EmeraldMint
                    state.earningTargetInr > RolloverEngine.BASE_EARNING_INR -> M6Colors.SignalAmber
                    else -> M6Colors.PureWhite
                }
                BentoArcTile(
                    index = 4,
                    label = "Daily Earning",
                    progress = state.earningLoggedInr.toFloat() / state.earningTargetInr.coerceAtLeast(1).toFloat(),
                    arcColor = earnColor,
                    centerPrimary = "₹${state.earningLoggedInr}",
                    centerSecondary = "goal ₹${state.earningTargetInr}",
                    isActive = false,
                    skipMotion = skipMotion,
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.EARNING) },
                    modifier = Modifier.weight(1f)
                )

                BentoArcTile(
                    index = 5,
                    label = "Sleep",
                    progress = if (state.sleepRunning) 0.65f else state.sleepLoggedMinutesToday.toFloat() / 480f,
                    arcColor = if (sleepDone || state.sleepRunning) M6Colors.PureWhite else M6Colors.MutedSilver,
                    centerPrimary = if (state.sleepRunning) {
                        formatMsOrHms(state.sleepLiveElapsedSeconds)
                    } else {
                        formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())
                    },
                    centerSecondary = if (state.sleepRunning) "sleeping" else "wake-up log",
                    isActive = state.sleepRunning,
                    skipMotion = skipMotion,
                    reduceMotion = state.reduceMotion,
                    onClick = { onOpenPillar(PillarDestination.SLEEP) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun BentoArcTile(
    index: Int,
    label: String,
    progress: Float,
    arcColor: Color,
    centerPrimary: String,
    centerSecondary: String,
    isActive: Boolean,
    skipMotion: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ObsidianGlassCard(
        isActive = isActive,
        reduceMotion = reduceMotion,
        onClick = onClick,
        contentPadding = 14.dp,
        modifier = modifier.staggeredEntrance(index = index, reduceMotion = reduceMotion)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = M6Colors.BoneText.copy(alpha = 0.88f)
                )
                if (isActive) {
                    ActiveBeaconDot(color = M6Colors.PureWhite, skipMotion = skipMotion)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            GlassArcRing(
                progress = progress,
                arcColor = arcColor,
                isActive = isActive,
                reduceMotion = reduceMotion,
                size = 112.dp,
                strokeWidth = 7.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = centerPrimary,
                        style = MonoTabularStyle.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = arcColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = centerSecondary,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = M6Colors.MutedSilver
                    )
                }
            }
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
