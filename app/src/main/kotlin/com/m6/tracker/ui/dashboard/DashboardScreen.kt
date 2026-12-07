package com.m6.tracker.ui.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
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

enum class PillarDestination {
    STUDY,
    WALK,
    SCREEN_TIME,
    EARNING,
    SLEEP
}

/**
 * Open Page — Displays ONLY the quote:
 * "This is not my potential. I need to push myself."
 * with smooth word-by-word landing animation and breathing ambient glow.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenQuoteScreen(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)

    val line1 = remember { listOf("This", "is", "not", "my", "potential.") }
    val line2 = remember { listOf("I", "need", "to", "push", "myself.") }
    val dividerScale = remember { Animatable(if (skipMotion) 1f else 0f) }

    LaunchedEffect(skipMotion) {
        if (!skipMotion) {
            delay(680L)
            dividerScale.animateTo(1f, tween(durationMillis = 700, easing = M6EaseOutExpo))
        }
    }

    val breatheScale = if (!skipMotion) {
        val inf = rememberInfiniteTransition(label = "quoteGlow")
        inf.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breatheScale"
        ).value
    } else 1f

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f - 20.dp.toPx())
            val radius = size.minDimension * 0.36f * breatheScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 36.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                line1.forEachIndexed { idx, word ->
                    LandingWord(
                        word = word,
                        delayMillis = 80L + idx * 75L,
                        isBold = false,
                        skipMotion = skipMotion
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                line2.forEachIndexed { idx, word ->
                    LandingWord(
                        word = word,
                        delayMillis = 460L + idx * 75L,
                        isBold = true,
                        skipMotion = skipMotion
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(2.dp)
                    .graphicsLayer {
                        scaleX = dividerScale.value
                        alpha = dividerScale.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

@Composable
private fun LandingWord(
    word: String,
    delayMillis: Long,
    isBold: Boolean,
    skipMotion: Boolean
) {
    val alpha = remember { Animatable(if (skipMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (skipMotion) 0f else 28f) }
    val scale = remember { Animatable(if (skipMotion) 1f else 0.94f) }

    LaunchedEffect(skipMotion, delayMillis) {
        if (!skipMotion) {
            delay(delayMillis)
            coroutineScope {
                launch { alpha.animateTo(1f, tween(580, easing = M6EaseOutExpo)) }
                launch { offsetY.animateTo(0f, tween(620, easing = M6EaseOutExpo)) }
                launch { scale.animateTo(1f, tween(620, easing = M6EaseOutExpo)) }
            }
        }
    }

    Text(
        text = word,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = 27.sp,
            lineHeight = 34.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = (-0.4).sp
        ),
        color = M6Colors.PureWhite,
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
            this.scaleX = scale.value
            this.scaleY = scale.value
        }
    )
}

fun formatHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return "%02d:%02d:%02d".format(h, m, s)
}

fun formatMsOrHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    return if (safe >= 3600L) {
        formatHms(safe)
    } else {
        val m = safe / 60L
        val s = safe % 60L
        "%02d:%02d".format(m, s)
    }
}

fun formatMinutesCompact(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return "${h}h ${m.toString().padStart(2, '0')}m"
}
