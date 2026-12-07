package com.m6.tracker.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.components.isSystemReducedMotion
import com.m6.tracker.ui.theme.M6Colors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Signature Motion Moment #1:
 * Pure black opening screen with "Don't forget the words" —
 * smooth fade-in -> brief hold -> slow fade-out with subtle boom (scale-up & dissolve).
 */
@Composable
fun SplashOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val skipMotion = reduceMotion || isSystemReducedMotion(context)

    val alpha = remember { Animatable(if (skipMotion) 1f else 0f) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(skipMotion) {
        if (skipMotion) {
            delay(500L)
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Smooth fade-in
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = M6EaseOutExpo)
        )
        // Phase 2: Brief hold
        delay(850L)
        // Phase 3: Slow fade-out with subtle boom scale-up & vanish
        coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1.18f,
                    animationSpec = tween(durationMillis = 650, easing = M6EaseOutExpo)
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 650, easing = M6EaseOutExpo)
                )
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                }
        ) {
            Text(
                text = "M6",
                style = MaterialTheme.typography.labelSmall,
                color = M6Colors.MutedSilver,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Don't forget the words",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = M6Colors.BoneText,
                textAlign = TextAlign.Center
            )
        }
    }
}
