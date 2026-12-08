package com.m6.tracker.ui.checklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.M6Page
import com.m6.tracker.domain.LooksMaxingProgram
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.Checklist3DMasterStage
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.TactileOutlinedButton
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.dashboard.formatHms
import com.m6.tracker.ui.dashboard.formatMinutesCompact
import com.m6.tracker.ui.dashboard.formatMsOrHms
import com.m6.tracker.ui.pillars.PillarPageScaffold
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun OverallChecklistScreen(
    viewModel: DashboardViewModel,
    onNavigatePage: (M6Page) -> Unit,
    onBack: () -> Unit
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val logicalDate = runCatching { LocalDate.parse(state.logicalDate) }.getOrElse { LocalDate.now() }
    val looksDueToday = LooksMaxingProgram.dueExercisesFor(logicalDate)
    val customTemplates = state.checklistTemplates

    val doneCount = state.overallCompletedCount
    val totalCount = state.overallTotalCount.coerceAtLeast(1)
    val progress = doneCount.toFloat() / totalCount.toFloat()
    val percent = (progress * 100f).roundToInt()

    val studyDone = state.studyLiveSeconds >= state.studyTargetMinutes * 60L
    val walkDone = state.walkLiveSeconds >= RolloverEngine.WALK_TARGET_MINUTES * 60L
    val screenDone = state.screenTimeMinutes <= RolloverEngine.SCREEN_TIME_LIMIT_MINUTES
    val earningDone = state.earningLoggedInr >= state.earningTargetInr
    val sleepDone = state.sleepLoggedMinutesToday >= RolloverEngine.SLEEP_TARGET_MINUTES.toLong()

    val allToggleableKeys = buildList {
        looksDueToday.forEach { add(it.tickKey) }
        customTemplates.forEach { add(LooksMaxingProgram.customTickKey(it.id)) }
    }

    PillarPageScaffold(
        title = "Overall Checklist",
        subtitle = "Day ${state.dayNumber} • Pillars + Looks Maxing + Daily Tasks",
        onBack = onBack
    ) {
        item {
            ObsidianGlassCard(contentPadding = 10.dp) {
                Checklist3DMasterStage(
                    progress = progress,
                    accentColor = M6Colors.PureWhite,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$percent%",
                            style = MonoTabularStyle.copy(fontSize = 38.sp, fontWeight = FontWeight.Bold),
                            color = if (doneCount == totalCount) M6Colors.EmeraldMint else M6Colors.PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$doneCount of $totalCount checked today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        if (allToggleableKeys.isNotEmpty()) {
            item {
                BatchCheckRow(
                    reduceMotion = state.reduceMotion,
                    onCheckAll = { viewModel.setTicksBatch(allToggleableKeys, completed = true) },
                    onClearAll = { viewModel.setTicksBatch(allToggleableKeys, completed = false) }
                )
            }
        }

        item {
            Text(
                text = "Core 5 Pillars (Live Auto-Tracked)",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                M6TickBoxRow(
                    title = "Study Focus",
                    subtitle = "${formatHms(state.studyLiveSeconds)} / ${formatMinutesCompact(state.studyTargetMinutes)}",
                    checked = studyDone,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.EmeraldMint,
                    badgeText = if (studyDone) "✓ DONE" else "OPEN ->",
                    onToggle = { onNavigatePage(M6Page.STUDY) }
                )
                M6TickBoxRow(
                    title = "Dedicated Walk",
                    subtitle = "${formatMsOrHms(state.walkLiveSeconds)} / 30:00 • ${state.walkLiveSteps} st",
                    checked = walkDone,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.CyanAccent,
                    badgeText = if (walkDone) "✓ DONE" else "OPEN ->",
                    onToggle = { onNavigatePage(M6Page.WALK) }
                )
                M6TickBoxRow(
                    title = "Screen Time (≤ 3h 00m)",
                    subtitle = if (state.hasUsageAccess) {
                        "${formatMinutesCompact(state.screenTimeMinutes)} / 3h 00m"
                    } else {
                        "Grant Usage Access"
                    },
                    checked = screenDone,
                    reduceMotion = state.reduceMotion,
                    accentColor = if (screenDone) M6Colors.EmeraldMint else M6Colors.AlertRed,
                    badgeText = if (screenDone) "✓ OK" else "OVER",
                    onToggle = { onNavigatePage(M6Page.SCREEN_TIME) }
                )
                M6TickBoxRow(
                    title = "Daily Earning (₹)",
                    subtitle = "₹${state.earningLoggedInr} / ₹${state.earningTargetInr}",
                    checked = earningDone,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.EmeraldMint,
                    badgeText = if (earningDone) "✓ DONE" else "OPEN ->",
                    onToggle = { onNavigatePage(M6Page.EARNING) }
                )
                M6TickBoxRow(
                    title = "Sleep (6h 00m min)",
                    subtitle = if (state.sleepLoggedMinutesToday > 0L) {
                        "Saved today: ${formatMinutesCompact(state.sleepLoggedMinutesToday.toInt())} / 6h 00m min"
                    } else {
                        "0h 00m / 6h 00m min • Tap to log"
                    },
                    checked = sleepDone,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.IndigoAccent,
                    badgeText = if (sleepDone) "✓ DONE" else "OPEN ->",
                    onToggle = { onNavigatePage(M6Page.SLEEP) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Looks Maxing Today",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.MutedSilver
                )
                TactileOutlinedButton(
                    text = "Schedule ->",
                    onClick = { onNavigatePage(M6Page.LOOKS_MAXING) },
                    reduceMotion = state.reduceMotion
                )
            }
        }

        items(looksDueToday, key = { "overall_${it.id}" }) { ex ->
            M6TickBoxRow(
                title = ex.title,
                subtitle = ex.scheduleLabel,
                checked = ex.tickKey in state.completedTickKeysToday,
                reduceMotion = state.reduceMotion,
                accentColor = M6Colors.CyanAccent,
                onToggle = { viewModel.toggleTick(ex.tickKey) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Checklist Items",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.MutedSilver
                )
                TactileOutlinedButton(
                    text = if (customTemplates.isEmpty()) "+ Add ->" else "Manage ->",
                    onClick = { onNavigatePage(M6Page.CHECKLIST) },
                    reduceMotion = state.reduceMotion
                )
            }
        }

        if (customTemplates.isEmpty()) {
            item {
                ObsidianGlassCard(
                    onClick = { onNavigatePage(M6Page.CHECKLIST) },
                    reduceMotion = state.reduceMotion,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "No custom checklist items yet. Tap here to add daily tick boxes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
            }
        } else {
            items(customTemplates, key = { "overall_custom_${it.id}" }) { item ->
                val tickKey = LooksMaxingProgram.customTickKey(item.id)
                M6TickBoxRow(
                    title = item.title,
                    subtitle = "Daily Checklist",
                    checked = tickKey in state.completedTickKeysToday,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.EmeraldMint,
                    onToggle = { viewModel.toggleTick(tickKey) }
                )
            }
        }
    }
}
