package com.m6.tracker.ui.checklist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m6.tracker.ui.components.M6EaseOutExpo
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.tactilePress
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle

@Composable
fun M6TickBoxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    reduceMotion: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = M6Colors.EmeraldMint,
    badgeText: String? = null,
    enabled: Boolean = true,
    onDelete: (() -> Unit)? = null
) {
    val boxFill by animateColorAsState(
        targetValue = if (checked) accentColor else Color.Transparent,
        animationSpec = if (reduceMotion) tween(0) else tween(200, easing = M6EaseOutExpo),
        label = "tickBoxFill"
    )
    val boxBorder by animateColorAsState(
        targetValue = if (checked) accentColor else M6Colors.HairlineStrong,
        animationSpec = if (reduceMotion) tween(0) else tween(200, easing = M6EaseOutExpo),
        label = "tickBoxBorder"
    )
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = { if (enabled) onToggle() },
        enabled = enabled,
        interactionSource = interaction,
        color = if (checked) M6Colors.CardElevated else M6Colors.CardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) accentColor.copy(alpha = 0.48f) else M6Colors.Hairline
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.tactilePress(interaction, reduceMotion) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(boxFill)
                    .border(1.5.dp, boxBorder, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Checked",
                        tint = M6Colors.OledBlack,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (checked) M6Colors.MutedSilver else M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = if (checked) M6Colors.DimSilver else M6Colors.MutedSilver
                )
            }

            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MonoTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = if (checked) accentColor else M6Colors.MutedSilver
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete item",
                        tint = M6Colors.MutedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BatchCheckRow(
    reduceMotion: Boolean,
    onCheckAll: () -> Unit,
    onClearAll: () -> Unit
) {
    ObsidianGlassCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val clearInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onClearAll,
                interactionSource = clearInteraction,
                color = Color.White.copy(alpha = 0.03f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.AlertRed.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .tactilePress(clearInteraction, reduceMotion)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "− Uncheck All",
                        style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = M6Colors.AlertRed
                    )
                }
            }

            val allInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onCheckAll,
                interactionSource = allInteraction,
                color = Color.White.copy(alpha = 0.03f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, M6Colors.EmeraldMint.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .tactilePress(allInteraction, reduceMotion)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Check All",
                        style = MonoTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = M6Colors.EmeraldMint
                    )
                }
            }
        }
    }
}
