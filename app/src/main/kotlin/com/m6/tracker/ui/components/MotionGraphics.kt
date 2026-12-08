package com.m6.tracker.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m6.tracker.ui.theme.M6Colors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    reduceMotion: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val baseModifier = if (onClick != null) {
        modifier
            .tactilePress(interaction, reduceMotion)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else {
        modifier
    }

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) M6Colors.HairlineStrong else M6Colors.Hairline
        ),
        modifier = baseModifier
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(M6Colors.GlassTop, M6Colors.GlassBottom)
                )
            )
        ) {
            Column(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}

@Composable
private fun rememberLoopPhase(reduceMotion: Boolean, durationMillis: Int = 6000): Float {
    val context = LocalContext.current
    if (reduceMotion || isSystemReducedMotion(context)) return 0.4f
    val inf = rememberInfiniteTransition(label = "loopPhase")
    val value by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseVal"
    )
    return value
}

/**
 * 3D Gyroscope wireframe rings + progress arc for Study Focus.
 */
@Composable
fun Study3DGyroStage(
    progress: Float,
    isActive: Boolean,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = if (isActive) 5200 else 11000)
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "studyProg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(234.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = 96.dp.toPx()

            val ringConfigs = listOf(
                Triple(0.38f, 0.7f, Color.White.copy(alpha = 0.24f)),
                Triple(-0.62f, -0.55f, M6Colors.CyanAccent.copy(alpha = 0.28f))
            )
            ringConfigs.forEach { (tiltRad, speedMul, color) ->
                val ry = abs(34.dp.toPx() * cos(phase * speedMul)) + 16.dp.toPx()
                val tiltDeg = Math.toDegrees((tiltRad + sin(phase * 0.5f) * 0.14f).toDouble()).toFloat()
                rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = color,
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // Progress circle
            val arcR = 76.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = arcR,
                center = Offset(cx, cy),
                style = Stroke(width = 6.dp.toPx())
            )
            if (animProgress > 0.005f) {
                drawArc(
                    color = if (animProgress >= 1f) M6Colors.EmeraldMint else Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting beacon
            val bx = cx + cos(phase * 1.4f) * rx
            val by = cy + sin(phase * 1.4f) * 34.dp.toPx()
            drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(bx, by))
        }
        content()
    }
}

/**
 * 3D Perspective Radar Rings + Live Step Cadence Bars for Dedicated Walk.
 */
@Composable
fun Walk3DRadarStage(
    isWalking: Boolean,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = if (isWalking) 3200 else 8000)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(234.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val norm = phase / (2f * PI).toFloat()

            for (i in 0 until 4) {
                val prog = (norm + i * 0.25f) % 1f
                val radX = 28.dp.toPx() + prog * 94.dp.toPx()
                val radY = radX * 0.40f
                val alpha = (1f - prog) * (if (isWalking) 0.65f else 0.22f)
                drawOval(
                    color = M6Colors.CyanAccent.copy(alpha = alpha),
                    topLeft = Offset(cx - radX, cy + 16.dp.toPx() - radY),
                    size = Size(radX * 2f, radY * 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Vertical cadence telemetry bars
            val amp = if (isWalking) 28.dp.toPx() else 8.dp.toPx()
            for (i in -8..8) {
                val x = cx + i * 11.dp.toPx()
                val barH = 10.dp.toPx() + abs(sin(phase * 2.4f + i * 0.45f)) * amp
                drawLine(
                    color = Color.White.copy(alpha = if (isWalking) 0.30f else 0.14f),
                    start = Offset(x, cy - 16.dp.toPx() - barH / 2f),
                    end = Offset(x, cy - 16.dp.toPx() + barH / 2f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        content()
    }
}

/**
 * 3D Perspective Tilted Gauge for Screen Time (2h 30m cap).
 */
@Composable
fun Screen3DGaugeStage(
    usedMinutes: Int,
    limitMinutes: Int,
    warningMinutes: Int,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val animRatio by animateFloatAsState(
        targetValue = (usedMinutes.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "screenRatio"
    )
    val fillColor = when {
        usedMinutes > limitMinutes -> M6Colors.AlertRed
        usedMinutes >= warningMinutes -> M6Colors.SignalAmber
        else -> M6Colors.EmeraldMint
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f + 12.dp.toPx()
            val r = 98.dp.toPx()

            scale(scaleX = 1f, scaleY = 0.74f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 152f,
                    sweepAngle = 236f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
                if (animRatio > 0.005f) {
                    drawArc(
                        color = fillColor,
                        startAngle = 152f,
                        sweepAngle = 236f * animRatio,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
        content()
    }
}

/**
 * 3D Spinning Vault Coin Rings for Daily Earning.
 */
@Composable
fun Earning3DCoinStage(
    progress: Float,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = 6400)
    val animProg by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "earnProg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val spinRx = abs(cos(phase * 0.9f)) * 78.dp.toPx() + 14.dp.toPx()
            val coinRy = 78.dp.toPx()

            drawOval(
                color = M6Colors.EmeraldMint.copy(alpha = 0.25f + 0.55f * animProg),
                topLeft = Offset(cx - spinRx, cy - coinRy),
                size = Size(spinRx * 2f, coinRy * 2f),
                style = Stroke(width = 3.dp.toPx())
            )
            rotate(degrees = sin(phase * 0.4f) * 20f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(cx - 92.dp.toPx(), cy - 32.dp.toPx()),
                    size = Size(184.dp.toPx(), 64.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        content()
    }
}

/**
 * 3D Celestial Night Orbits + Drifting Stars for Sleep.
 */
@Composable
fun Sleep3DCelestialStage(
    isSleeping: Boolean,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = if (isSleeping) 7000 else 12000)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            for (i in 0 until 14) {
                val sx = cx + sin(i * 1.9f + phase * 0.35f) * 112.dp.toPx()
                val sy = cy + cos(i * 2.3f - phase * 0.25f) * 68.dp.toPx()
                drawCircle(
                    color = M6Colors.IndigoAccent.copy(alpha = if (isSleeping) 0.55f else 0.25f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            rotate(degrees = Math.toDegrees(phase.toDouble()).toFloat() * 0.35f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = M6Colors.IndigoAccent.copy(alpha = if (isSleeping) 0.72f else 0.35f),
                    topLeft = Offset(cx - 92.dp.toPx(), cy - 42.dp.toPx()),
                    size = Size(184.dp.toPx(), 84.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        content()
    }
}

/**
 * 3D Symmetry Facet Wireframe + Progress Halo for Looks Maxing.
 */
@Composable
fun Looks3DFacetStage(
    progress: Float,
    isRestDay: Boolean,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = 7600)
    val animProg by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "looksProg"
    )
    val accent = if (animProg >= 1f) M6Colors.EmeraldMint else M6Colors.CyanAccent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = 90.dp.toPx()
            val tiltWidth = abs(cos(phase * 0.8f)) * 46.dp.toPx() + 26.dp.toPx()
            val facetH = 80.dp.toPx()

            // Rotating wireframe 3D symmetry prism
            rotate(degrees = sin(phase * 0.5f) * 14f, pivot = Offset(cx, cy)) {
                drawLine(accent.copy(alpha = 0.25f), Offset(cx, cy - facetH), Offset(cx + tiltWidth, cy), 1.5.dp.toPx())
                drawLine(accent.copy(alpha = 0.25f), Offset(cx + tiltWidth, cy), Offset(cx, cy + facetH), 1.5.dp.toPx())
                drawLine(accent.copy(alpha = 0.25f), Offset(cx, cy + facetH), Offset(cx - tiltWidth, cy), 1.5.dp.toPx())
                drawLine(accent.copy(alpha = 0.25f), Offset(cx - tiltWidth, cy), Offset(cx, cy - facetH), 1.5.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.14f), Offset(cx - tiltWidth, cy), Offset(cx + tiltWidth, cy), 1.dp.toPx())
            }

            // Outer orbital symmetry ring + progress arc
            val arcR = 76.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = arcR,
                center = Offset(cx, cy),
                style = Stroke(width = 6.dp.toPx())
            )
            if (animProg > 0.005f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animProg,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val orbitRadius = if (isRestDay) rx * 0.85f else rx
            val bx = cx + cos(phase * 1.1f) * orbitRadius
            val by = cy + sin(phase * 1.1f) * 32.dp.toPx()
            drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(bx, by))
        }
        content()
    }
}

/**
 * 3D Concentric Matrix Rings for Daily Checklist & Overall Command Checklist.
 */
@Composable
fun Checklist3DMasterStage(
    progress: Float,
    accentColor: Color,
    reduceMotion: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val phase = rememberLoopPhase(reduceMotion, durationMillis = 8200)
    val animProg by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "checklistProg"
    )
    val resolvedAccent = if (animProg >= 1f) M6Colors.EmeraldMint else accentColor

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            rotate(degrees = Math.toDegrees(phase.toDouble()).toFloat() * 0.28f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(cx - 98.dp.toPx(), cy - 38.dp.toPx()),
                    size = Size(196.dp.toPx(), 76.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            rotate(degrees = -Math.toDegrees(phase.toDouble()).toFloat() * 0.22f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = resolvedAccent.copy(alpha = 0.22f),
                    topLeft = Offset(cx - 98.dp.toPx(), cy - 38.dp.toPx()),
                    size = Size(196.dp.toPx(), 76.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            val arcR = 74.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = arcR,
                center = Offset(cx, cy),
                style = Stroke(width = 7.dp.toPx())
            )
            if (animProg > 0.005f) {
                drawArc(
                    color = resolvedAccent,
                    startAngle = -90f,
                    sweepAngle = 360f * animProg,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}
