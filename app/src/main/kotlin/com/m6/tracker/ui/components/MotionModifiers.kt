package com.m6.tracker.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * Shared ease-out expo curve from motion-figure / studio-motion-web.
 */
val M6EaseOutExpo = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

fun isSystemReducedMotion(context: Context): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    return scale == 0f
}

/**
 * Signature Motion Moment #2:
 * Staggered card entrance using GPU-composited translationY and alpha only.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    reduceMotion: Boolean
): Modifier = composed {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val progress = remember(index, skipMotion) {
        Animatable(if (skipMotion) 1f else 0f)
    }

    LaunchedEffect(index, skipMotion) {
        if (!skipMotion) {
            delay((index.coerceAtMost(8) * 45L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = M6EaseOutExpo)
            )
        }
    }

    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 24f
    }
}

/**
 * Signature Motion Moment #3:
 * Tactile spring press scale using GPU-composited scaleX / scaleY only.
 */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    reduceMotion: Boolean
): Modifier = composed {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !skipMotion) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "tactilePressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
