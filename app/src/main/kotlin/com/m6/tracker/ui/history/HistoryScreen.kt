package com.m6.tracker.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.dashboard.formatMinutesCompact
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedCell by remember { mutableStateOf<HeatmapCell?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "180-DAY TRACKER",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = M6Colors.BoneText
                )
                Text(
                    text = "Tap any active or past day cell to inspect all 5 pillars.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = M6Colors.MutedSilver
                )
            }
        }

        // 180-day Heatmap Card (15 columns x 12 rows = 180 days)
        item {
            Surface(
                color = M6Colors.CardSurface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, M6Colors.Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAY 1 — DAY 180 HEATMAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = M6Colors.MutedSilver
                        )
                        HeatmapLegend()
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val rows = remember(state.cells) { state.cells.chunked(15) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rows.forEach { rowCells ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowCells.forEach { cell ->
                                    val fillColor = heatmapCellColor(cell)
                                    val borderColor = when {
                                        cell.isToday -> M6Colors.BoneText
                                        cell.isFuture -> M6Colors.Hairline
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(fillColor)
                                            .border(
                                                width = if (cell.isToday || cell.isFuture) 1.dp else 0.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(2.dp)
                                            )
                                            .clickable(enabled = !cell.isFuture || cell.log != null) {
                                                selectedCell = cell
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "DAILY LOGS",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver
            )
        }

        if (state.logsDesc.isEmpty()) {
            item {
                Surface(
                    color = M6Colors.CardSurface,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, M6Colors.Hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No daily logs recorded yet. Start today's Study or Walk timer from the Today tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.logsDesc, key = { it.logicalDate }) { log ->
                DailyLogRowCard(
                    log = log,
                    onClick = {
                        selectedCell = HeatmapCell(
                            dayNumber = log.dayNumber,
                            logicalDate = log.logicalDate,
                            log = log,
                            isFuture = false,
                            isToday = false
                        )
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    val sheetCell = selectedCell
    if (sheetCell != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedCell = null },
            containerColor = M6Colors.CardSurface
        ) {
            DayDetailSheetContent(cell = sheetCell)
        }
    }
}

@Composable
private fun HeatmapLegend() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("0", style = MaterialTheme.typography.labelSmall, color = M6Colors.DimSilver)
        listOf(
            Color(0xFF161616),
            Color(0xFF333D14),
            Color(0xFF668014),
            Color(0xFF99C408),
            M6Colors.AcidLime
        ).forEach { color ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, RoundedCornerShape(1.dp))
            )
        }
        Text("5", style = MaterialTheme.typography.labelSmall, color = M6Colors.AcidLime)
    }
}

private fun heatmapCellColor(cell: HeatmapCell): Color {
    if (cell.isFuture) return Color(0xFF090909)
    val log = cell.log ?: return Color(0xFF161616)
    return when (log.completedPillarsCount()) {
        0 -> Color(0xFF1A1A1A)
        1, 2 -> Color(0xFF333D14)
        3 -> Color(0xFF668014)
        4 -> Color(0xFF99C408)
        else -> M6Colors.AcidLime
    }
}

@Composable
private fun DailyLogRowCard(
    log: DailyLogEntity,
    onClick: () -> Unit
) {
    val pillars = log.completedPillarsCount()
    val studyMin = (log.studyCompletedSeconds / 60L).toInt()
    val walkMin = (log.walkDurationSeconds / 60L).toInt()

    Surface(
        color = M6Colors.CardSurface,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, M6Colors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAY ${log.dayNumber}  •  ${log.logicalDate}",
                    style = MonoTabularStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = M6Colors.BoneText
                )
                Text(
                    text = "$pillars / 5",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pillars == 5) M6Colors.AcidLime else M6Colors.MutedSilver
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Study ${formatMinutesCompact(studyMin)}/${formatMinutesCompact(log.studyTargetMinutes)}  •  Walk ${walkMin}m (${log.walkSteps} st)  •  ₹${log.earningLoggedInr}/${log.earningTargetInr}",
                style = MonoTabularStyle.copy(fontSize = 11.sp),
                color = M6Colors.MutedSilver
            )
        }
    }
}

@Composable
private fun DayDetailSheetContent(cell: HeatmapCell) {
    val log = cell.log
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "DAY ${cell.dayNumber}  •  ${cell.logicalDate}",
            style = MaterialTheme.typography.headlineMedium,
            color = M6Colors.BoneText
        )
        if (log == null) {
            Text(
                text = "No activity recorded on this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = M6Colors.MutedSilver
            )
        } else {
            val studyMin = (log.studyCompletedSeconds / 60L).toInt()
            val walkMin = (log.walkDurationSeconds / 60L).toInt()
            DetailMetricRow(
                label = "01 Study",
                value = "${formatMinutesCompact(studyMin)} / ${formatMinutesCompact(log.studyTargetMinutes)}",
                done = log.isStudyComplete
            )
            DetailMetricRow(
                label = "02 Walk",
                value = "${walkMin}m / ${RolloverEngine.WALK_TARGET_MINUTES}m (${log.walkSteps} steps)",
                done = log.isWalkComplete
            )
            DetailMetricRow(
                label = "03 Screen Time",
                value = "${formatMinutesCompact(log.screenTimeMinutes)} / 2h 30m",
                done = log.isScreenTimeUnderLimit
            )
            DetailMetricRow(
                label = "04 Earnings",
                value = "₹${log.earningLoggedInr} / ₹${log.earningTargetInr}",
                done = log.isEarningComplete
            )
            DetailMetricRow(
                label = "05 Sleep",
                value = if (log.sleepDurationMinutes > 0L) formatMinutesCompact(log.sleepDurationMinutes.toInt()) else "Not logged",
                done = log.isSleepLogged
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DetailMetricRow(
    label: String,
    value: String,
    done: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = M6Colors.MutedSilver)
        Text(
            text = value,
            style = MonoTabularStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = if (done) M6Colors.AcidLime else M6Colors.BoneText
        )
    }
}
