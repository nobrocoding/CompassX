package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalInstrumentColors = staticCompositionLocalOf {
    buildPaletteColors(
        palette = InstrumentPalette.VERMILION,
        isDark = true,
        isAmoled = false,
        highContrast = false,
    ).second
}

object AzimuthTheme {
    val colors: InstrumentExtendedColors
        @Composable get() = LocalInstrumentColors.current
}

@Composable
fun AzimuthAppTheme(
    surfaceMode: SurfaceMode = SurfaceMode.DARK,
    palette: InstrumentPalette = InstrumentPalette.VERMILION,
    highContrast: Boolean = false,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (surfaceMode) {
        SurfaceMode.SYSTEM -> systemDark
        SurfaceMode.LIGHT -> false
        SurfaceMode.DARK, SurfaceMode.AMOLED -> true
    }
    val isAmoled = surfaceMode == SurfaceMode.AMOLED

    val context = LocalContext.current
    val (colorScheme, extColors) = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val baseDyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val dynScheme = if (isAmoled) {
            baseDyn.copy(
                background = AmoledSurface,
                surface = AmoledSurface,
                surfaceContainerLowest = AmoledSurface,
                surfaceContainerLow = AmoledContainerLow,
                surfaceContainer = AmoledContainerLow,
                surfaceContainerHigh = AmoledContainerHigh,
                surfaceContainerHighest = AmoledContainerHighest,
            )
        } else baseDyn
        val onCanvas = if (highContrast) {
            if (isDark) Color.White else Color.Black
        } else dynScheme.onSurface
        val muted = if (highContrast) onCanvas.copy(alpha = 0.85f) else dynScheme.onSurfaceVariant
        val ext = InstrumentExtendedColors(
            surfaceCanvas = dynScheme.background,
            cardLow = dynScheme.surfaceContainerLow,
            cardHigh = dynScheme.surfaceContainerHigh,
            cardHighest = dynScheme.surfaceContainerHighest,
            onCanvas = onCanvas,
            onCanvasMuted = muted,
            accent = dynScheme.primary,
            onAccent = dynScheme.onPrimary,
            accentSoft = dynScheme.primary.copy(alpha = 0.16f),
            outlineSubtle = if (highContrast) onCanvas.copy(alpha = 0.55f) else dynScheme.outlineVariant,
            success = if (isDark) SuccessGreen else Color(0xFF15803D),
            warning = if (isDark) WarningAmber else Color(0xFFB45309),
            danger = if (isDark) ErrorRed else Color(0xFFBA1A1A),
            ringMajorTick = onCanvas,
            ringMinorTick = muted.copy(alpha = if (highContrast) 0.6f else 0.42f),
            highContrast = highContrast,
            isDark = isDark,
        )
        dynScheme to ext
    } else {
        buildPaletteColors(
            palette = palette,
            isDark = isDark,
            isAmoled = isAmoled,
            highContrast = highContrast,
        )
    }

    CompositionLocalProvider(LocalInstrumentColors provides extColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AzimuthTypography,
            content = content,
        )
    }
}
