package com.nexora.downloader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun NexoraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val nexoraColors = if (darkTheme) DarkNexoraColors else LightNexoraColors
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = nexoraColors.primary,
            onPrimary = nexoraColors.onPrimary,
            primaryContainer = nexoraColors.primaryContainer,
            secondary = nexoraColors.secondary,
            onSecondary = nexoraColors.onSecondary,
            background = nexoraColors.bgStart,
            onBackground = nexoraColors.textPrimary,
            surface = nexoraColors.glassSurfaceElevated,
            onSurface = nexoraColors.textPrimary,
            surfaceVariant = nexoraColors.glassSurface,
            onSurfaceVariant = nexoraColors.textSecondary,
            outline = nexoraColors.glassBorder,
            error = nexoraColors.danger
        )
    } else {
        lightColorScheme(
            primary = nexoraColors.primary,
            onPrimary = nexoraColors.onPrimary,
            primaryContainer = nexoraColors.primaryContainer,
            secondary = nexoraColors.secondary,
            onSecondary = nexoraColors.onSecondary,
            background = nexoraColors.bgStart,
            onBackground = nexoraColors.textPrimary,
            surface = nexoraColors.glassSurfaceElevated,
            onSurface = nexoraColors.textPrimary,
            surfaceVariant = nexoraColors.glassSurface,
            onSurfaceVariant = nexoraColors.textSecondary,
            outline = nexoraColors.glassBorder,
            error = nexoraColors.danger
        )
    }

    CompositionLocalProvider(LocalNexoraColors provides nexoraColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = NexoraTypography,
            content = content
        )
    }
}
