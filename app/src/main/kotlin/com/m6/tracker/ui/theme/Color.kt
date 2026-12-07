package com.m6.tracker.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Solar Telemetry — True OLED Dark Palette (no lime).
 */
object M6Colors {
    val OledBlack = Color(0xFF000000)
    val CardSurface = Color(0xFF0C0E12)
    val CardElevated = Color(0xFF141820)
    val Hairline = Color(0xFF1E242E)
    val HairlineStrong = Color(0xFF2C3442)

    val BoneText = Color(0xFFF4F4F5)
    val MutedSilver = Color(0xFF8B95A5)
    val DimSilver = Color(0xFF525B6B)

    // Distinct pillar accents
    val SolarOrange = Color(0xFFFF5A1F)   // Study Timer, "Me vs Me", primary focus
    val ElectricCyan = Color(0xFF00E5FF)  // Dedicated Walk & Step Telemetry
    val EmeraldMint = Color(0xFF10B981)   // Cleared pillars & Earnings
    val SignalAmber = Color(0xFFF59E0B)   // 2h warning & Penalty
    val AlertRed = Color(0xFFFF3B30)      // 2h 30m limit hit & Miss streak
    val NightIndigo = Color(0xFF818CF8)   // Sleep Dial
}
