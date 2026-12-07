package com.m6.tracker.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Monochrome Obsidian Glass palette inspired by the user's reference video.
 */
object M6Colors {
    val OledBlack = Color(0xFF000000)
    val CardSurface = Color(0xFF0C0C0E)
    val CardElevated = Color(0xFF16161A)
    val GlassTop = Color(0x14FFFFFF)
    val GlassBottom = Color(0x05FFFFFF)
    val Hairline = Color(0x1CFFFFFF)
    val HairlineStrong = Color(0x38FFFFFF)

    val BoneText = Color(0xFFFFFFFF)
    val MutedSilver = Color(0xFFA1A1AA)
    val DimSilver = Color(0xFF52525B)

    // Sleek monochrome primary + minimal semantic accents
    val PureWhite = Color(0xFFFFFFFF)
    val EmeraldMint = Color(0xFF34D399)   // Goal cleared
    val SignalAmber = Color(0xFFFBBF24)   // 2h warning & study penalty
    val AlertRed = Color(0xFFF87171)      // 2h 30m limit hit & miss streak
}
