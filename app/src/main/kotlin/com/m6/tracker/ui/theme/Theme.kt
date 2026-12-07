package com.m6.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val M6DarkColorScheme = darkColorScheme(
    primary = M6Colors.SolarOrange,
    onPrimary = M6Colors.OledBlack,
    secondary = M6Colors.ElectricCyan,
    onSecondary = M6Colors.OledBlack,
    tertiary = M6Colors.EmeraldMint,
    background = M6Colors.OledBlack,
    onBackground = M6Colors.BoneText,
    surface = M6Colors.CardSurface,
    onSurface = M6Colors.BoneText,
    surfaceVariant = M6Colors.CardElevated,
    onSurfaceVariant = M6Colors.MutedSilver,
    outline = M6Colors.Hairline,
    error = M6Colors.AlertRed,
    onError = M6Colors.BoneText
)

@Composable
fun M6Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = M6DarkColorScheme,
        typography = M6Typography,
        content = content
    )
}
