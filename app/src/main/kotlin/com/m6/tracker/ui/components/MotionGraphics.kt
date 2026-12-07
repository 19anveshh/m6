package com.m6.tracker.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m6.tracker.ui.theme.M6Colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 5-pillar segmented mission ring for the Mission Hub header.
 */
@Composable
fun MissionHubRing(
    studyDone: Boolean,
    walkDone: Boolean,
    screenOk: Boolean,
    earningDone: Boolean,
    sleepDone: Boolean,
    reduceMotion: Boolean,
    size: Dp = 124.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val segments = listOf(
        studyDone to M6Colors.SolarOrange,
        walkDone to M6Colors.ElectricCyan,
        screenOk to M6Colors.SignalAmber,
        earningDone to M6Colors.EmeraldMint,
        sleepDone to M6Colors.NightIndigo
    )
    val sweepFraction by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) tween(0) else tween(520, easing = M6EaseOutExpo),
        label = "hubRingSweep"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 7.dp.toPx()
            val pad = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            val gapDeg = 10f
            val totalPerSeg = 360f / 5f
            val sweepDeg = (totalPerSeg - gapDeg) * sweepFraction

            segments.forEachIndexed { index, (done, color) ->
                val startAngle = -90f + index * totalPerSeg + gapDeg / 2f
                drawArc(
                    color = M6Colors.HairlineStrong,
                    startAngle = startAngle,
                    sweepAngle = totalPerSeg - gapDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (done) {
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Watchmaker-style kinetic telemetry ring with 60 radial ticks + animated arc + live tip beacon.
 */
@Composable
fun KineticTelemetryRing(
    progress: Float,
    accentColor: Color,
    isActive: Boolean,
    reduceMotion: Boolean,
    size: Dp = 236.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (skipMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "ringProgress"
    )

    val pulseAlpha = if (isActive && !skipMotion) {
        val inf = rememberInfiniteTransition(label = "ringPulse")
        inf.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = M6EaseOutExpo),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ringPulseAlpha"
        ).value
    } else if (isActive) 0.7f else 0f

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f - 4.dp.toPx()
            val arcR = outerR - 14.dp.toPx()
            val strokePx = 10.dp.toPx()

            // 60 precision telemetry ticks
            for (i in 0 until 60) {
                val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                val isMajor = i % 5 == 0
                val innerTick = outerR - (if (isMajor) 8.dp.toPx() else 4.dp.toPx())
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                val passed = i / 60f <= animatedProgress
                drawLine(
                    color = if (passed) accentColor.copy(alpha = 0.85f) else M6Colors.HairlineStrong,
                    start = Offset(center.x + innerTick * cosA, center.y + innerTick * sinA),
                    end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Base track
            drawCircle(
                color = M6Colors.Hairline,
                radius = arcR,
                center = center,
                style = Stroke(width = strokePx)
            )

            // Active pulse aura
            if (pulseAlpha > 0.01f) {
                drawCircle(
                    color = accentColor.copy(alpha = pulseAlpha * 0.16f),
                    radius = arcR - strokePx,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Progress sweep
            val sweep = animatedProgress * 360f
            if (sweep > 0.5f) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR, center.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Tip indicator
                val tipRad = Math.toRadians((sweep - 90f).toDouble())
                val tipX = center.x + arcR * cos(tipRad).toFloat()
                val tipY = center.y + arcR * sin(tipRad).toFloat()
                drawCircle(
                    color = M6Colors.BoneText,
                    radius = 4.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }
        }
        content()
    }
}

/**
 * Live GPU-drawn biometric step wave for the Dedicated Walk page.
 */
@Composable
fun WalkPulseWaveCanvas(
    isWalking: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val phase = if (isWalking && !skipMotion) {
        val inf = rememberInfiniteTransition(label = "walkWave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "walkPhase"
        ).value
    } else 0f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val midY = size.height / 2f
        val amp = if (isWalking) size.height * 0.34f else 2.dp.toPx()
        val path = Path()
        val steps = 72
        for (i in 0..steps) {
            val xFrac = i.toFloat() / steps
            val x = xFrac * size.width
            val envelope = sin(xFrac * PI).toFloat()
            val y = midY + sin(xFrac * 4f * PI + phase).toFloat() * amp * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = if (isWalking) M6Colors.ElectricCyan else M6Colors.HairlineStrong,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Semicircular 220-degree gauge for Screen Time (0m -> 150m cap with 120m warning marker).
 */
@Composable
fun ScreenTimeGaugeCanvas(
    usedMinutes: Int,
    limitMinutes: Int,
    warningMinutes: Int,
    reduceMotion: Boolean,
    size: Dp = 230.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val ratio = (usedMinutes.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 1.15f)
    val animRatio by animateFloatAsState(
        targetValue = ratio.coerceAtMost(1f),
        animationSpec = if (skipMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "screenGauge"
    )

    val fillColor = when {
        usedMinutes > limitMinutes -> M6Colors.AlertRed
        usedMinutes >= warningMinutes -> M6Colors.SignalAmber
        else -> M6Colors.EmeraldMint
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 14.dp.toPx()
            val pad = strokePx / 2f + 10.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            val startDeg = 160f
            val totalDeg = 220f

            // Track
            drawArc(
                color = M6Colors.Hairline,
                startAngle = startDeg,
                sweepAngle = totalDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 2h warning marker tick
            val warnAngle = startDeg + totalDeg * (warningMinutes.toFloat() / limitMinutes.toFloat())
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = arcSize.width / 2f
            val warnRad = Math.toRadians(warnAngle.toDouble())
            drawLine(
                color = M6Colors.SignalAmber,
                start = Offset(center.x + (r - 12.dp.toPx()) * cos(warnRad).toFloat(), center.y + (r - 12.dp.toPx()) * sin(warnRad).toFloat()),
                end = Offset(center.x + (r + 12.dp.toPx()) * cos(warnRad).toFloat(), center.y + (r + 12.dp.toPx()) * sin(warnRad).toFloat()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Progress fill
            if (animRatio > 0.005f) {
                drawArc(
                    color = fillColor,
                    startAngle = startDeg,
                    sweepAngle = totalDeg * animRatio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

/**
 * Calm orbital night dial for Sleep Calculator page.
 */
@Composable
fun SleepDialCanvas(
    isSleeping: Boolean,
    reduceMotion: Boolean,
    size: Dp = 216.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val sweepAngleOffset = if (isSleeping && !skipMotion) {
        val inf = rememberInfiniteTransition(label = "sleepOrbit")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sleepAngle"
        ).value
    } else 0f

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f - 10.dp.toPx()

            drawCircle(
                color = M6Colors.Hairline,
                radius = r,
                center = center,
                style = Stroke(width = 6.dp.toPx())
            )
            drawCircle(
                color = M6Colors.Hairline,
                radius = r - 18.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            if (isSleeping) {
                drawArc(
                    color = M6Colors.NightIndigo,
                    startAngle = sweepAngleOffset - 90f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}
