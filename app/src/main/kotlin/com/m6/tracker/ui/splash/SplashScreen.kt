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
 * Signature Motion Moment #1:
 * Studio kinetic opening for "Me vs Me":
 * 1. Hairline tactical sweep + M6 kicker
 * 2. Dual "Me" confrontation sliding in from left/right around a spring-punched "vs"
 * 3. Tension hold with subtle prime ring
 * 4. Boom dissolve: radial shockwave ring + radial ticks + outward typography burst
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

    val leftMeOffset = remember { Animatable(if (skipMotion) 0f else -72f) }
    val rightMeOffset = remember { Animatable(if (skipMotion) 0f else 72f) }
    val wordsAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }

    val vsScale = remember { Animatable(if (skipMotion) 1f else 0.4f) }
    val vsAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }

    val groupScale = remember { Animatable(1f) }
    val groupAlpha = remember { Animatable(1f) }

    val shockwaveProgress = remember { Animatable(0f) }
    val shockwaveAlpha = remember { Animatable(0f) }

    LaunchedEffect(skipMotion) {
        if (skipMotion) {
            delay(480L)
            onFinished()
            return@LaunchedEffect
        }

        // Beat 1: Tactical crosshair line + M6 kicker
        coroutineScope {
            launch {
                lineScale.animateTo(1f, tween(durationMillis = 360, easing = M6EaseOutExpo))
            }
            launch {
                kickerAlpha.animateTo(1f, tween(durationMillis = 320, easing = M6EaseOutExpo))
            }
            launch {
                kickerY.animateTo(0f, tween(durationMillis = 320, easing = M6EaseOutExpo))
            }
        }

        // Beat 2: "Me" <- -> "Me" kinetic confrontation + "vs" spring lock
        coroutineScope {
            launch {
                wordsAlpha.animateTo(1f, tween(durationMillis = 420, easing = M6EaseOutExpo))
            }
            launch {
                leftMeOffset.animateTo(0f, tween(durationMillis = 520, easing = M6EaseOutExpo))
            }
            launch {
                rightMeOffset.animateTo(0f, tween(durationMillis = 520, easing = M6EaseOutExpo))
            }
            launch {
                delay(140L)
                vsAlpha.animateTo(1f, tween(durationMillis = 200))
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

        // Beat 3: High-tension hold
        delay(720L)

        // Beat 4: Boom dissolve + radial shockwave burst
        coroutineScope {
            launch {
                shockwaveAlpha.snapTo(0.9f)
                shockwaveAlpha.animateTo(0f, tween(durationMillis = 620, easing = M6EaseOutExpo))
            }
            launch {
                shockwaveProgress.animateTo(1f, tween(durationMillis = 620, easing = M6EaseOutExpo))
            }
            launch {
                groupScale.animateTo(1.26f, tween(durationMillis = 600, easing = M6EaseOutExpo))
            }
            launch {
                leftMeOffset.animateTo(-28f, tween(durationMillis = 600, easing = M6EaseOutExpo))
            }
            launch {
                rightMeOffset.animateTo(28f, tween(durationMillis = 600, easing = M6EaseOutExpo))
            }
            launch {
                groupAlpha.animateTo(0f, tween(durationMillis = 580, easing = M6EaseOutExpo))
            }
        }

        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(M6Colors.OledBlack),
        contentAlignment = Alignment.Center
    ) {
        // GPU-drawn radial shockwave & tactical ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val p = shockwaveProgress.value
            val sAlpha = shockwaveAlpha.value

            if (sAlpha > 0.01f) {
                val baseRadius = size.minDimension * 0.14f
                val maxRadius = size.minDimension * 0.56f
                val currentRadius = baseRadius + (maxRadius - baseRadius) * p

                drawCircle(
                    color = M6Colors.AcidLime.copy(alpha = sAlpha * 0.75f),
                    radius = currentRadius,
                    center = center,
                    style = Stroke(width = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f))
                )

                drawCircle(
                    color = M6Colors.BoneText.copy(alpha = sAlpha * 0.35f),
                    radius = currentRadius * 0.72f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // 8 crisp radial kinetic ticks
                val innerR = currentRadius * 0.85f
                val outerR = currentRadius + 16.dp.toPx() * (1f - p * 0.5f)
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    drawLine(
                        color = M6Colors.AcidLime.copy(alpha = sAlpha * 0.8f),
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
                    color = M6Colors.AcidLime,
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

            // Razor-thin kinetic baseline sweep
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(1.5.dp)
                    .graphicsLayer {
                        scaleX = lineScale.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .background(M6Colors.AcidLime.copy(alpha = 0.75f))
            )
        }
    }
}
