package com.m6.tracker.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.random.Random

private data class BurstParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val speedScale: Float
)

/**
 * Video-inspired opening sequence for "Me vs Me":
 * Atmospheric fade-in -> hold -> radial particle burst + shockwave zoom-through dissolve.
 */
@Composable
fun SplashOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)

    val textAlpha = remember { Animatable(if (skipMotion) 1f else 0f) }
    val textScale = remember { Animatable(if (skipMotion) 1f else 0.92f) }
    val burstProgress = remember { Animatable(0f) }
    val burstAlpha = remember { Animatable(0f) }

    val particles = remember {
        val rng = Random(42)
        List(72) {
            BurstParticle(
                angleRad = (rng.nextFloat() * 2f * Math.PI).toFloat(),
                distanceFactor = 0.25f + rng.nextFloat() * 0.75f,
                radiusDp = 0.9f + rng.nextFloat() * 2.1f,
                speedScale = 0.6f + rng.nextFloat() * 0.6f
            )
        }
    }

    LaunchedEffect(skipMotion) {
        if (skipMotion) {
            delay(460L)
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Soft glow entrance
        coroutineScope {
            launch { textAlpha.animateTo(1f, tween(520, easing = M6EaseOutExpo)) }
            launch { textScale.animateTo(1f, tween(520, easing = M6EaseOutExpo)) }
        }

        // Phase 2: Brief hold
        delay(760L)

        // Phase 3: Radial particle explosion + zoom-through dissolve
        coroutineScope {
            launch {
                burstAlpha.snapTo(0.95f)
                burstAlpha.animateTo(0f, tween(650, easing = M6EaseOutExpo))
            }
            launch {
                burstProgress.animateTo(1f, tween(650, easing = M6EaseOutExpo))
            }
            launch {
                textScale.animateTo(2.45f, tween(620, easing = M6EaseOutExpo))
            }
            launch {
                textAlpha.animateTo(0f, tween(540, easing = M6EaseOutExpo))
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
        // Subtle ambient bloom behind "Me vs Me" + particle burst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val bloomRadius = size.minDimension * 0.42f

            if (textAlpha.value > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f * textAlpha.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = bloomRadius
                    ),
                    radius = bloomRadius,
                    center = center
                )
            }

            val bAlpha = burstAlpha.value
            val p = burstProgress.value
            if (bAlpha > 0.01f) {
                val maxR = size.maxDimension * 0.56f
                val ringR = (24.dp.toPx()) + maxR * p

                drawCircle(
                    color = Color.White.copy(alpha = bAlpha * 0.65f),
                    radius = ringR,
                    center = center,
                    style = Stroke(width = (2.5.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f))
                )
                drawCircle(
                    color = Color.White.copy(alpha = bAlpha * 0.28f),
                    radius = ringR * 0.68f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                for (particle in particles) {
                    val dist = maxR * particle.distanceFactor * (p * particle.speedScale)
                    val px = center.x + dist * cos(particle.angleRad)
                    val py = center.y + dist * sin(particle.angleRad)
                    val trailDist = (dist - 18.dp.toPx() * p).coerceAtLeast(0f)
                    val tx = center.x + trailDist * cos(particle.angleRad)
                    val ty = center.y + trailDist * sin(particle.angleRad)

                    drawLine(
                        color = Color.White.copy(alpha = bAlpha * 0.45f),
                        start = Offset(tx, ty),
                        end = Offset(px, py),
                        strokeWidth = particle.radiusDp.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = bAlpha),
                        radius = particle.radiusDp.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Text(
            text = "Me vs Me",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp
            ),
            color = M6Colors.PureWhite,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    alpha = textAlpha.value
                    scaleX = textScale.value
                    scaleY = textScale.value
                }
        )
    }
}
