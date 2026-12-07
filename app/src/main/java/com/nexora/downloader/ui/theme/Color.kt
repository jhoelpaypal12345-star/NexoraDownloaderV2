package com.nexora.downloader.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class NexoraColors(
    val isDark: Boolean,
    val bgStart: Color,
    val bgCenter: Color,
    val bgEnd: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val sidebarBackground: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val focusRing: Color,
    val focusGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val trackBackground: Color
)

val LightNexoraColors = NexoraColors(
    isDark = false,
    bgStart = Color(0xFFF3F7FD),
    bgCenter = Color(0xFFEDF3FB),
    bgEnd = Color(0xFFE4F4F4),
    glassSurface = Color(0xDCFFFFFF),
    glassSurfaceElevated = Color(0xF2FFFFFF),
    glassBorder = Color(0xB3CBD5E1),
    sidebarBackground = Color(0xE8FFFFFF),
    primary = Color(0xFF1D5BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0EBFF),
    secondary = Color(0xFF0EA5A4),
    onSecondary = Color(0xFFFFFFFF),
    focusRing = Color(0xFF1D5BFF),
    focusGlow = Color(0x281D5BFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    success = Color(0xFF0F9D58),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    trackBackground = Color(0xFFE2E8F0)
)

val DarkNexoraColors = NexoraColors(
    isDark = true,
    bgStart = Color(0xFF070D19),
    bgCenter = Color(0xFF0C1526),
    bgEnd = Color(0xFF091B26),
    glassSurface = Color(0xCC132036),
    glassSurfaceElevated = Color(0xE61A2B47),
    glassBorder = Color(0x6638BDF8),
    sidebarBackground = Color(0xE60D1729),
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF061322),
    primaryContainer = Color(0xFF16324F),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF04201E),
    focusRing = Color(0xFF38BDF8),
    focusGlow = Color(0x3338BDF8),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    trackBackground = Color(0xFF1E293B)
)

val LocalNexoraColors = staticCompositionLocalOf { LightNexoraColors }
