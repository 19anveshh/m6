package com.m6.tracker.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.components.isSystemReducedMotion
import com.m6.tracker.ui.theme.M6Colors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature Motion Moment #1 (Solar Telemetry):
 * "Me vs Me" 5-beat studio kinetic confrontation + dual SolarOrange / ElectricCyan shockwave.
 */
@Composable
fun SplashOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)

    val kickerAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }
    val kickerY = remember { Animatable(if (skipMotion) 0f else 18f) }
    val lineScale = remember { Animatable(if (skipMotion) 1f else 0f) }

    val leftMeOffset = remember { Animatable(if (skipMotion) 0f else -76f) }
    val rightMeOffset = remember { Animatable(if (skipMotion) 0f else 76f) }
    val wordsAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }

    val vsScale = remember { Animatable(if (skipMotion) 1f else 0.4f) }
    val vsAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }

    val groupScale = remember { Animatable(1f) }
    val groupAlpha = remember { Animatable(1f) }

    val shockwaveProgress = remember { Animatable(0f) }
    val shockwaveAlpha = remember { Animatable(0f) }

    LaunchedEffect(skipMotion) {
        if (skipMotion) {
            delay(460L)
            onFinished()
            return@LaunchedEffect
        }

        // Beat 1: Tactical baseline + M6 // 180 kicker
        coroutineScope {
            launch { lineScale.animateTo(1f, tween(360, easing = M6EaseOutExpo)) }
            launch { kickerAlpha.animateTo(1f, tween(320, easing = M6EaseOutExpo)) }
            launch { kickerY.animateTo(0f, tween(320, easing = M6EaseOutExpo)) }
        }

        // Beat 2: Dual "Me" confrontation + spring-punched "vs"
        coroutineScope {
            launch { wordsAlpha.animateTo(1f, tween(420, easing = M6EaseOutExpo)) }
            launch { leftMeOffset.animateTo(0f, tween(520, easing = M6EaseOutExpo)) }
            launch { rightMeOffset.animateTo(0f, tween(520, easing = M6EaseOutExpo)) }
            launch {
                delay(140L)
                vsAlpha.animateTo(1f, tween(200))
            }
            launch {
                delay(140L)
                vsScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }

        // Beat 3: Tension hold
        delay(680L)

        // Beat 4: Boom dissolve + SolarOrange / ElectricCyan radial shockwave
        coroutineScope {
            launch {
                shockwaveAlpha.snapTo(0.92f)
                shockwaveAlpha.animateTo(0f, tween(620, easing = M6EaseOutExpo))
            }
            launch { shockwaveProgress.animateTo(1f, tween(620, easing = M6EaseOutExpo)) }
            launch { groupScale.animateTo(1.26f, tween(600, easing = M6EaseOutExpo)) }
            launch { leftMeOffset.animateTo(-28f, tween(600, easing = M6EaseOutExpo)) }
            launch { rightMeOffset.animateTo(28f, tween(600, easing = M6EaseOutExpo)) }
            launch { groupAlpha.animateTo(0f, tween(580, easing = M6EaseOutExpo)) }
        }

        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(M6Colors.OledBlack),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val p = shockwaveProgress.value
            val sAlpha = shockwaveAlpha.value

            if (sAlpha > 0.01f) {
                val baseRadius = size.minDimension * 0.14f
                val maxRadius = size.minDimension * 0.58f
                val currentRadius = baseRadius + (maxRadius - baseRadius) * p

                // Primary Solar Orange shockwave ring
                drawCircle(
                    color = M6Colors.SolarOrange.copy(alpha = sAlpha * 0.8f),
                    radius = currentRadius,
                    center = center,
                    style = Stroke(width = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f))
                )

                // Echo Electric Cyan inner ring
                drawCircle(
                    color = M6Colors.ElectricCyan.copy(alpha = sAlpha * 0.45f),
                    radius = currentRadius * 0.72f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // 8 radial telemetry burst ticks
                val innerR = currentRadius * 0.85f
                val outerR = currentRadius + 16.dp.toPx() * (1f - p * 0.5f)
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    val tickColor = if (i % 2 == 0) M6Colors.SolarOrange else M6Colors.ElectricCyan
                    drawLine(
                        color = tickColor.copy(alpha = sAlpha * 0.85f),
                        start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                        end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = groupScale.value
                    scaleY = groupScale.value
                    alpha = groupAlpha.value
                }
        ) {
            Text(
                text = "M6 // 180",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver,
                letterSpacing = 4.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = kickerAlpha.value
                    translationY = kickerY.value
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Me",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    ),
                    color = M6Colors.BoneText,
                    modifier = Modifier.graphicsLayer {
                        alpha = wordsAlpha.value
                        translationX = leftMeOffset.value
                    }
                )

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "vs",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = M6Colors.SolarOrange,
                    modifier = Modifier.graphicsLayer {
                        alpha = vsAlpha.value
                        scaleX = vsScale.value
                        scaleY = vsScale.value
                    }
                )

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "Me",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    ),
                    color = M6Colors.BoneText,
                    modifier = Modifier.graphicsLayer {
                        alpha = wordsAlpha.value
                        translationX = rightMeOffset.value
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .width(164.dp)
                    .height(2.dp)
                    .graphicsLayer {
                        scaleX = lineScale.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(M6Colors.SolarOrange, M6Colors.ElectricCyan)
                        )
                    )
            )
        }
    }
}
