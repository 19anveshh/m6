package com.m6.tracker.ui.checklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LooksMaxingProgram
import com.m6.tracker.ui.components.Looks3DFacetStage
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.pillars.PillarPageScaffold
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun LooksMaxingScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val logicalDate = runCatching { LocalDate.parse(state.logicalDate) }.getOrElse { LocalDate.now() }
    val dayOfWeek = logicalDate.dayOfWeek
    val dayLabel = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())

    val dueAlternating = LooksMaxingProgram.alternatingExercisesFor(dayOfWeek)
    val nightlyList = LooksMaxingProgram.dailyNightExercises
    val offTodayAlternating = LooksMaxingProgram.alternatingExercises.filter { !it.isScheduledOn(dayOfWeek) }
    val dueTotal = dueAlternating.size + nightlyList.size
    val doneToday = (dueAlternating + nightlyList).count { it.tickKey in state.completedTickKeysToday }
    val progress = if (dueTotal > 0) doneToday.toFloat() / dueTotal.toFloat() else 1f
    val isRestDay = LooksMaxingProgram.isAlternatingRestDay(logicalDate)
    val allDueKeys = (dueAlternating + nightlyList).map { it.tickKey }

    PillarPageScaffold(
        title = "Looks Maxing",
        subtitle = "$dayLabel • Alternating day block + Night routine",
        onBack = onBack
    ) {
        item {
            ObsidianGlassCard(contentPadding = 10.dp) {
                Looks3DFacetStage(
                    progress = progress,
                    isRestDay = isRestDay,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$doneToday / $dueTotal",
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = if (doneToday == dueTotal) M6Colors.EmeraldMint else M6Colors.PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isRestDay) "Sunday • Alternating Rest + 3 Night" else "$dayLabel due exercises",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            BatchCheckRow(
                reduceMotion = state.reduceMotion,
                onCheckAll = { viewModel.setTicksBatch(allDueKeys, completed = true) },
                onClearAll = { viewModel.setTicksBatch(allDueKeys, completed = false) }
            )
        }

        item {
            Text(
                text = "Today's Scheduled Day Block ($dayLabel)",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        if (isRestDay) {
            item {
                ObsidianGlassCard(contentPadding = 16.dp) {
                    Text(
                        text = "Sunday Recovery (Rest Day)",
                        style = MaterialTheme.typography.titleMedium,
                        color = M6Colors.CyanAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Thumb Pulling, Chin Tucks, and Chin Holds rest on Sunday. Complete your 3 Night exercises below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
            }
        } else {
            items(dueAlternating, key = { it.id }) { ex ->
                M6TickBoxRow(
                    title = ex.title,
                    subtitle = ex.scheduleLabel,
                    checked = ex.tickKey in state.completedTickKeysToday,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.CyanAccent,
                    badgeText = "TODAY",
                    onToggle = { viewModel.toggleTick(ex.tickKey) }
                )
            }
        }

        item {
            Text(
                text = "Night Routine (Daily • All 7 Nights)",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.MutedSilver
            )
        }

        items(nightlyList, key = { it.id }) { ex ->
            M6TickBoxRow(
                title = ex.title,
                subtitle = ex.scheduleLabel,
                checked = ex.tickKey in state.completedTickKeysToday,
                reduceMotion = state.reduceMotion,
                accentColor = M6Colors.EmeraldMint,
                badgeText = "NIGHT",
                onToggle = { viewModel.toggleTick(ex.tickKey) }
            )
        }

        if (offTodayAlternating.isNotEmpty()) {
            item {
                Text(
                    text = "Off Today (Other Alternate Days)",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.DimSilver
                )
            }

            items(offTodayAlternating, key = { "off_${it.id}" }) { ex ->
                M6TickBoxRow(
                    title = ex.title,
                    subtitle = "Scheduled: ${ex.scheduleLabel}",
                    checked = false,
                    enabled = false,
                    reduceMotion = state.reduceMotion,
                    badgeText = "REST",
                    onToggle = {}
                )
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text(
                    text = "Weekly Blueprint",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val days = listOf(
                        DayOfWeek.MONDAY to "M",
                        DayOfWeek.TUESDAY to "T",
                        DayOfWeek.WEDNESDAY to "W",
                        DayOfWeek.THURSDAY to "T",
                        DayOfWeek.FRIDAY to "F",
                        DayOfWeek.SATURDAY to "S",
                        DayOfWeek.SUNDAY to "S"
                    )
                    days.forEach { (dow, shortLabel) ->
                        val isToday = dow == dayOfWeek
                        val tag = when (dow) {
                            DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY -> "Thumb"
                            DayOfWeek.SUNDAY -> "Rest"
                            else -> "Chin"
                        }
                        Surface(
                            color = if (isToday) M6Colors.CardElevated else M6Colors.OledBlack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isToday) M6Colors.CyanAccent else M6Colors.Hairline
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MonoTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (isToday) M6Colors.PureWhite else M6Colors.MutedSilver
                                )
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (tag == "Rest") M6Colors.DimSilver else M6Colors.CyanAccent
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Mon/Wed/Fri: Thumb Pulling • Tue/Thu/Sat: Chin Tucks + Chin Holds • Sun: Rest • Every Night: Eye Pulling, Lip Up, Lip Drag",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = M6Colors.MutedSilver
                )
            }
        }
    }
}
