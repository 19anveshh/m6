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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m6.tracker.ui.theme.M6Colors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Obsidian Glass surface card matching the reference video's soft diagonal specular sheen.
 */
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
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else {
        modifier
    }

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(24.dp),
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

/**
 * Sleek horizontal glowing-orb progress track from the Study hero card in the video.
 */
@Composable
fun OrbProgressTrack(
    progress: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val clamped = progress.coerceIn(0.02f, 1f)
    val animProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (skipMotion) tween(0) else tween(320, easing = M6EaseOutExpo),
        label = "orbProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val midY = size.height / 2f
        val trackWidth = size.width
        val dotX = (trackWidth * animProgress).coerceIn(6.dp.toPx(), trackWidth - 6.dp.toPx())

        // Base thin track
        drawLine(
            color = Color.White.copy(alpha = 0.16f),
            start = Offset(0f, midY),
            end = Offset(trackWidth, midY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Active fill track
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(0f, midY),
            end = Offset(dotX, midY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Orb glow + core
        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = 9.dp.toPx(),
            center = Offset(dotX, midY)
        )
        drawCircle(
            color = Color.White,
            radius = 4.5.dp.toPx(),
            center = Offset(dotX, midY)
        )
    }
}

/**
 * 280-degree glowing circular arc matching the 2x2 Bento tiles and detail rings in the video.
 */
@Composable
fun GlassArcRing(
    progress: Float,
    arcColor: Color,
    isActive: Boolean,
    reduceMotion: Boolean,
    size: Dp = 110.dp,
    strokeWidth: Dp = 7.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val clamped = progress.coerceIn(0f, 1f)
    val animProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (skipMotion) tween(0) else tween(380, easing = M6EaseOutExpo),
        label = "glassArc"
    )

    val glowPulse = if (isActive && !skipMotion) {
        val inf = rememberInfiniteTransition(label = "arcGlow")
        inf.animateFloat(
            initialValue = 0.18f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = M6EaseOutExpo),
                repeatMode = RepeatMode.Reverse
            ),
            label = "arcGlowAlpha"
        ).value
    } else 0.18f

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val pad = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            val startDeg = 130f
            val totalSweep = 280f

            // Track
            drawArc(
                color = Color.White.copy(alpha = 0.11f),
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val activeSweep = (totalSweep * animProgress).coerceAtLeast(if (animProgress > 0f) 4f else 0f)
            if (activeSweep > 0f) {
                // Soft bloom halo
                drawArc(
                    color = arcColor.copy(alpha = glowPulse),
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                // Crisp arc
                drawArc(
                    color = arcColor,
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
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
 * Live GPU-drawn cadence wave for the Dedicated Walk page.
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
            .height(48.dp)
    ) {
        val midY = size.height / 2f
        val amp = if (isWalking) size.height * 0.34f else 1.5.dp.toPx()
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
            color = if (isWalking) Color.White else Color.White.copy(alpha = 0.16f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ActiveBeaconDot(color: Color, skipMotion: Boolean) {
    if (skipMotion) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "activeBeacon")
    val pulseScale by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = M6EaseOutExpo),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = M6EaseOutExpo),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .size(6.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
                alpha = pulseAlpha
            }
            .background(color, CircleShape)
    )
}
