package com.m6.tracker.ui.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m6.tracker.data.local.db.DailyLogEntity
import com.m6.tracker.domain.RolloverEngine
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.isSystemReducedMotion
import com.m6.tracker.ui.components.tactilePress
import com.m6.tracker.ui.dashboard.formatMinutesCompact
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class GraphMetric(
    val label: String,
    val accent: Color,
    val targetLabel: String
) {
    OVERALL("Overall %", M6Colors.PureWhite, "5/5 Pillars"),
    STUDY("Study", M6Colors.EmeraldMint, "Min 2h 00m"),
    WALK("Walk", M6Colors.CyanAccent, "Goal 30m"),
    SCREEN("Screen", M6Colors.SignalAmber, "Max 3h 00m"),
    EARNING("Earning", M6Colors.EmeraldMint, "Goal ₹100"),
    SLEEP("Sleep", M6Colors.IndigoAccent, "Min 6h 00m")
}

@Immutable
private data class GraphPoint(
    val dayNumber: Int,
    val logicalDate: String,
    val value: Float,
    val target: Float,
    val formattedValue: String,
    val formattedTarget: String,
    val isMet: Boolean
)

@Composable
fun HistoryProgressGraphCard(
    logsAsc: List<DailyLogEntity>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedMetric by remember { mutableStateOf(GraphMetric.OVERALL) }
    val recentLogs = remember(logsAsc) { logsAsc.takeLast(14) }
    val points = remember(recentLogs, selectedMetric) {
        buildGraphPoints(recentLogs, selectedMetric)
    }
    var selectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val revealProgress = remember { Animatable(if (skipMotion) 1f else 0f) }

    LaunchedEffect(selectedMetric, points.size, skipMotion) {
        if (skipMotion) {
            revealProgress.snapTo(1f)
        } else {
            revealProgress.snapTo(0f)
            revealProgress.animateTo(1f, tween(durationMillis = 520, easing = M6EaseOutExpo))
        }
    }

    val maxScale = remember(points, selectedMetric) {
        val rawMax = points.maxOfOrNull { max(it.value, it.target) } ?: when (selectedMetric) {
            GraphMetric.OVERALL -> 100f
            GraphMetric.STUDY -> 120f
            GraphMetric.WALK -> 30f
            GraphMetric.SCREEN -> 180f
            GraphMetric.EARNING -> 100f
            GraphMetric.SLEEP -> 360f
        }
        (rawMax * 1.18f).coerceAtLeast(1f)
    }

    ObsidianGlassCard(contentPadding = 16.dp, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Analytics & Trends",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Text(
                    text = "${selectedMetric.targetLabel} • Last ${recentLogs.size.coerceAtLeast(1)} day(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = M6Colors.MutedSilver
                )
            }
            val activePoint = points.getOrNull(selectedIndex)
            if (activePoint != null) {
                Surface(
                    color = M6Colors.CardElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (activePoint.isMet) M6Colors.EmeraldMint.copy(alpha = 0.55f) else M6Colors.HairlineStrong
                    )
                ) {
                    Text(
                        text = "Day ${activePoint.dayNumber}: ${activePoint.formattedValue}",
                        style = MonoTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = if (activePoint.isMet) M6Colors.EmeraldMint else M6Colors.BoneText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphMetric.entries.forEach { metric ->
                val selected = metric == selectedMetric
                val chipInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { selectedMetric = metric },
                    interactionSource = chipInteraction,
                    color = if (selected) metric.accent.copy(alpha = 0.16f) else M6Colors.OledBlack,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) metric.accent else M6Colors.Hairline
                    ),
                    modifier = Modifier.tactilePress(chipInteraction, reduceMotion)
                ) {
                    Text(
                        text = metric.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) metric.accent else M6Colors.MutedSilver,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (points.isEmpty()) {
            Text(
                text = "Start Day 1 activity to populate your trend graph.",
                style = MaterialTheme.typography.bodyMedium,
                color = M6Colors.MutedSilver
            )
        } else {
            val lineColor = selectedMetric.accent
            val targetValue = points.last().target
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty()) {
                                val slotCount = points.size
                                val padH = 20.dp.toPx()
                                val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                                val idx = if (slotCount == 1) 0 else {
                                    (((offset.x - padH) / usableW) * (slotCount - 1))
                                        .roundToInt()
                                        .coerceIn(0, slotCount - 1)
                                }
                                selectedIndex = idx
                            }
                        }
                    }
            ) {
                val padLeft = 18.dp.toPx()
                val padRight = 18.dp.toPx()
                val padTop = 16.dp.toPx()
                val padBottom = 18.dp.toPx()
                val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baselineY = padTop + plotH

                // Subtle horizontal reference grid
                for (step in 0..3) {
                    val y = padTop + (plotH * step / 3f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(padLeft, y),
                        end = Offset(padLeft + plotW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Target / Limit dashed threshold line
                val targetRatio = (targetValue / maxScale).coerceIn(0f, 1f)
                val targetY = baselineY - targetRatio * plotH
                drawLine(
                    color = M6Colors.MutedSilver.copy(alpha = 0.55f),
                    start = Offset(padLeft, targetY),
                    end = Offset(padLeft + plotW, targetY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dashEffect
                )

                val coords = points.mapIndexed { idx, p ->
                    val x = if (points.size == 1) {
                        padLeft + plotW / 2f
                    } else {
                        padLeft + (idx.toFloat() / (points.size - 1).toFloat()) * plotW
                    }
                    val y = baselineY - ((p.value / maxScale).coerceIn(0f, 1f) * plotH * revealProgress.value)
                    Offset(x, y)
                }

                // Vertical backdrop bars behind each point (great on Day 1 and multi-day!)
                val barW = if (points.size <= 4) 26.dp.toPx() else (plotW / (points.size * 1.9f)).coerceIn(8.dp.toPx(), 20.dp.toPx())
                coords.forEachIndexed { idx, pt ->
                    val pointData = points[idx]
                    val barColor = when {
                        selectedMetric == GraphMetric.SCREEN && !pointData.isMet -> M6Colors.AlertRed
                        pointData.isMet -> M6Colors.EmeraldMint
                        else -> lineColor
                    }
                    val barHeight = (baselineY - pt.y).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = barColor.copy(alpha = if (idx == selectedIndex) 0.34f else 0.16f),
                        topLeft = Offset(pt.x - barW / 2f, baselineY - barHeight),
                        size = Size(barW, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                // Smooth area + curve when 2+ days logged
                if (coords.size >= 2) {
                    val linePath = Path()
                    val fillPath = Path()
                    linePath.moveTo(coords.first().x, coords.first().y)
                    fillPath.moveTo(coords.first().x, baselineY)
                    fillPath.lineTo(coords.first().x, coords.first().y)

                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                    fillPath.lineTo(coords.last().x, baselineY)
                    fillPath.close()

                    clipRect(right = padLeft + plotW * revealProgress.value) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                startY = padTop,
                                endY = baselineY
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Glowing point markers
                coords.forEachIndexed { idx, pt ->
                    val pointData = points[idx]
                    val dotColor = when {
                        selectedMetric == GraphMetric.SCREEN && !pointData.isMet -> M6Colors.AlertRed
                        pointData.isMet -> M6Colors.EmeraldMint
                        else -> lineColor
                    }
                    val isSelected = idx == selectedIndex
                    if (isSelected) {
                        drawCircle(
                            color = dotColor.copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = dotColor,
                        radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }

            val inspected = points.getOrNull(selectedIndex)
            if (inspected != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day ${inspected.dayNumber} • ${inspected.logicalDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = M6Colors.MutedSilver
                    )
                    Text(
                        text = "${inspected.formattedValue} / ${inspected.formattedTarget}",
                        style = MonoTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = if (inspected.isMet) M6Colors.EmeraldMint else M6Colors.BoneText
                    )
                }
            }
        }
    }
}

@Composable
fun LatestDayPillarBarsCard(
    latestLog: DailyLogEntity?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (latestLog == null) return

    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val animFill = remember { Animatable(if (skipMotion) 1f else 0f) }

    LaunchedEffect(latestLog.updatedAtMillis, skipMotion) {
        if (skipMotion) {
            animFill.snapTo(1f)
        } else {
            animFill.snapTo(0f)
            animFill.animateTo(1f, tween(durationMillis = 480, easing = M6EaseOutExpo))
        }
    }

    val studyMin = (latestLog.studyCompletedSeconds / 60L).toInt()
    val walkMin = (latestLog.walkDurationSeconds / 60L).toInt()
    val sleepMin = latestLog.sleepDurationMinutes.toInt()
    val screenMin = latestLog.screenTimeMinutes

    ObsidianGlassCard(contentPadding = 16.dp, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Day ${latestLog.dayNumber} Pillar Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = M6Colors.BoneText
            )
            Text(
                text = "${latestLog.completedPillarsCount()} / 5 done",
                style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = if (latestLog.completedPillarsCount() == 5) M6Colors.EmeraldMint else M6Colors.PureWhite
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PillarBarRow(
                label = "Study Focus",
                valueLabel = "${formatMinutesCompact(studyMin)} / ${formatMinutesCompact(latestLog.studyTargetMinutes)}",
                fraction = (studyMin.toFloat() / latestLog.studyTargetMinutes.coerceAtLeast(1).toFloat()) * animFill.value,
                color = if (latestLog.isStudyComplete) M6Colors.EmeraldMint else M6Colors.PureWhite,
                done = latestLog.isStudyComplete
            )
            PillarBarRow(
                label = "Dedicated Walk",
                valueLabel = "${walkMin}m / ${RolloverEngine.WALK_TARGET_MINUTES}m (${latestLog.walkSteps} st)",
                fraction = (walkMin.toFloat() / RolloverEngine.WALK_TARGET_MINUTES.toFloat()) * animFill.value,
                color = M6Colors.CyanAccent,
                done = latestLog.isWalkComplete
            )
            PillarBarRow(
                label = "Screen Time",
                valueLabel = "${formatMinutesCompact(screenMin)} / 3h 00m max",
                fraction = (screenMin.toFloat() / RolloverEngine.SCREEN_TIME_LIMIT_MINUTES.toFloat()) * animFill.value,
                color = if (latestLog.isScreenTimeUnderLimit) M6Colors.EmeraldMint else M6Colors.AlertRed,
                done = latestLog.isScreenTimeUnderLimit
            )
            PillarBarRow(
                label = "Daily Earning",
                valueLabel = "₹${latestLog.earningLoggedInr} / ₹${latestLog.earningTargetInr}",
                fraction = (latestLog.earningLoggedInr.toFloat() / latestLog.earningTargetInr.coerceAtLeast(1).toFloat()) * animFill.value,
                color = M6Colors.EmeraldMint,
                done = latestLog.isEarningComplete
            )
            PillarBarRow(
                label = "Sleep",
                valueLabel = "${formatMinutesCompact(sleepMin)} / 6h 00m min",
                fraction = (sleepMin.toFloat() / RolloverEngine.SLEEP_TARGET_MINUTES.toFloat()) * animFill.value,
                color = M6Colors.IndigoAccent,
                done = latestLog.isSleepLogged
            )
        }
    }
}

@Composable
private fun PillarBarRow(
    label: String,
    valueLabel: String,
    fraction: Float,
    color: Color,
    done: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(if (done) M6Colors.EmeraldMint else M6Colors.DimSilver, CircleShape)
                )
                Text(
                    text = if (done) "✓ $label" else label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = if (done) M6Colors.EmeraldMint else M6Colors.BoneText
                )
            }
            Text(
                text = valueLabel,
                style = MonoTabularStyle.copy(fontSize = 11.sp),
                color = M6Colors.MutedSilver
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (done) M6Colors.EmeraldMint else color)
            )
        }
    }
}

private fun buildGraphPoints(
    logsAsc: List<DailyLogEntity>,
    metric: GraphMetric
): List<GraphPoint> {
    return logsAsc.map { log ->
        when (metric) {
            GraphMetric.OVERALL -> {
                val done = log.completedPillarsCount()
                val pct = (done / 5f) * 100f
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = pct,
                    target = 100f,
                    formattedValue = "$done/5 (${pct.roundToInt()}%)",
                    formattedTarget = "5/5",
                    isMet = done == 5
                )
            }
            GraphMetric.STUDY -> {
                val min = (log.studyCompletedSeconds / 60L).toFloat()
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = min,
                    target = log.studyTargetMinutes.toFloat(),
                    formattedValue = formatMinutesCompact(min.toInt()),
                    formattedTarget = formatMinutesCompact(log.studyTargetMinutes),
                    isMet = log.isStudyComplete
                )
            }
            GraphMetric.WALK -> {
                val min = (log.walkDurationSeconds / 60L).toFloat()
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = min,
                    target = RolloverEngine.WALK_TARGET_MINUTES.toFloat(),
                    formattedValue = "${min.toInt()}m (${log.walkSteps} st)",
                    formattedTarget = "${RolloverEngine.WALK_TARGET_MINUTES}m",
                    isMet = log.isWalkComplete
                )
            }
            GraphMetric.SCREEN -> {
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = log.screenTimeMinutes.toFloat(),
                    target = RolloverEngine.SCREEN_TIME_LIMIT_MINUTES.toFloat(),
                    formattedValue = formatMinutesCompact(log.screenTimeMinutes),
                    formattedTarget = "3h 00m max",
                    isMet = log.isScreenTimeUnderLimit
                )
            }
            GraphMetric.EARNING -> {
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = log.earningLoggedInr.toFloat(),
                    target = log.earningTargetInr.toFloat(),
                    formattedValue = "₹${log.earningLoggedInr}",
                    formattedTarget = "₹${log.earningTargetInr}",
                    isMet = log.isEarningComplete
                )
            }
            GraphMetric.SLEEP -> {
                GraphPoint(
                    dayNumber = log.dayNumber,
                    logicalDate = log.logicalDate,
                    value = log.sleepDurationMinutes.toFloat(),
                    target = RolloverEngine.SLEEP_TARGET_MINUTES.toFloat(),
                    formattedValue = formatMinutesCompact(log.sleepDurationMinutes.toInt()),
                    formattedTarget = "6h 00m min",
                    isMet = log.isSleepLogged
                )
            }
        }
    }
}
