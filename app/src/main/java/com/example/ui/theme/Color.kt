package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Shared Semantic Tokens from design-spec.md
val VermilionAccent = Color(0xFFD9381E)
val SuccessGreen = Color(0xFF22C55E)
val WarningAmber = Color(0xFFF59E0B)
val ErrorRed = Color(0xFFEF4444)

// Core AMOLED Surfaces
val AmoledSurface = Color(0xFF000000)
val AmoledContainerLow = Color(0xFF0A0A0C)
val AmoledContainerHigh = Color(0xFF141417)
val AmoledContainerHighest = Color(0xFF1E1E22)

enum class SurfaceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

enum class InstrumentPalette(
    val label: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchSurface: Color,
) {
    VERMILION(
        label = "OnePlus Vermilion",
        subtitle = "Precision crimson default",
        swatchPrimary = Color(0xFFD9381E),
        swatchSecondary = Color(0xFFFD8771),
        swatchSurface = Color(0xFF0E0E11),
    ),
    BOTANICAL(
        label = "Botanical",
        subtitle = "Expressive forest lime",
        swatchPrimary = Color(0xFF8CE668),
        swatchSecondary = Color(0xFF266D36),
        swatchSurface = Color(0xFF0F1511),
    ),
    COBALT(
        label = "Cobalt",
        subtitle = "Telemetry cyan blue",
        swatchPrimary = Color(0xFF67E8F9),
        swatchSecondary = Color(0xFF1D4ED8),
        swatchSurface = Color(0xFF0F141A),
    ),
    TERRACOTTA(
        label = "Terracotta",
        subtitle = "Warm burnt clay tone",
        swatchPrimary = Color(0xFFC85228),
        swatchSecondary = Color(0xFFE07A4B),
        swatchSurface = Color(0xFF171210),
    ),
    ULTRAVIOLET(
        label = "Ultraviolet",
        subtitle = "Deep royal violet pulse",
        swatchPrimary = Color(0xFF8B5CF6),
        swatchSecondary = Color(0xFFC4B5FD),
        swatchSurface = Color(0xFF14111B),
    ),
    MONOCHROME(
        label = "Monochrome",
        subtitle = "Swiss titanium contrast",
        swatchPrimary = Color(0xFFFFFFFF),
        swatchSecondary = Color(0xFF3F3F46),
        swatchSurface = Color(0xFF111113),
    ),
}

@Immutable
data class InstrumentExtendedColors(
    val surfaceCanvas: Color,
    val cardLow: Color,
    val cardHigh: Color,
    val cardHighest: Color,
    val onCanvas: Color,
    val onCanvasMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val outlineSubtle: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val ringMajorTick: Color,
    val ringMinorTick: Color,
    val highContrast: Boolean,
    val isDark: Boolean,
)

fun buildPaletteColors(
    palette: InstrumentPalette,
    isDark: Boolean,
    isAmoled: Boolean,
    highContrast: Boolean,
): Pair<ColorScheme, InstrumentExtendedColors> {
    if (!isDark) {
        return buildLightPalette(palette, highContrast)
    }
    return buildDarkPalette(palette, isAmoled, highContrast)
}

private fun buildDarkPalette(
    palette: InstrumentPalette,
    isAmoled: Boolean,
    highContrast: Boolean,
): Pair<ColorScheme, InstrumentExtendedColors> {
    val baseSurface: Color
    val baseLow: Color
    val baseHigh: Color
    val baseHighest: Color
    val onSurface: Color
    val onSurfaceVariant: Color
    val accent: Color
    val onAccent: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val tertiary: Color
    val outlineVariant: Color

    when (palette) {
        InstrumentPalette.VERMILION -> {
            baseSurface = Color(0xFF0E0E11)
            baseLow = Color(0xFF18181B)
            baseHigh = Color(0xFF222228)
            baseHighest = Color(0xFF2E2E36)
            onSurface = Color(0xFFF4F4F6)
            onSurfaceVariant = Color(0xFFA1A1AA)
            accent = Color(0xFFD9381E)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFFD9381E)
            onPrimaryContainer = Color(0xFFFFFCFF)
            tertiary = Color(0xFFF59E0B)
            outlineVariant = Color(0xFF3F3F46)
        }
        InstrumentPalette.BOTANICAL -> {
            baseSurface = Color(0xFF0F1511)
            baseLow = Color(0xFF171E19)
            baseHigh = Color(0xFF232C25)
            baseHighest = Color(0xFF2D372F)
            onSurface = Color(0xFFE0E6E0)
            onSurfaceVariant = Color(0xFFB9C7BB)
            accent = Color(0xFF8CE668)
            onAccent = Color(0xFF0B2900)
            primaryContainer = Color(0xFF266D36)
            onPrimaryContainer = Color(0xFFE4FFE0)
            tertiary = Color(0xFFA3E635)
            outlineVariant = Color(0xFF3B4A3E)
        }
        InstrumentPalette.COBALT -> {
            baseSurface = Color(0xFF0F141A)
            baseLow = Color(0xFF161C24)
            baseHigh = Color(0xFF212934)
            baseHighest = Color(0xFF2B3543)
            onSurface = Color(0xFFE1E7EF)
            onSurfaceVariant = Color(0xFFB6C3D4)
            accent = Color(0xFF67E8F9)
            onAccent = Color(0xFF002A33)
            primaryContainer = Color(0xFF1D4ED8)
            onPrimaryContainer = Color(0xFFEFF6FF)
            tertiary = Color(0xFF38BDF8)
            outlineVariant = Color(0xFF384659)
        }
        InstrumentPalette.TERRACOTTA -> {
            baseSurface = Color(0xFF171210)
            baseLow = Color(0xFF201A17)
            baseHigh = Color(0xFF2C231F)
            baseHighest = Color(0xFF372D28)
            onSurface = Color(0xFFEDE0DA)
            onSurfaceVariant = Color(0xFFD6BEB4)
            accent = Color(0xFFC85228)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFFC85228)
            onPrimaryContainer = Color(0xFFFFF7ED)
            tertiary = Color(0xFFE07A4B)
            outlineVariant = Color(0xFF4D3E37)
        }
        InstrumentPalette.ULTRAVIOLET -> {
            baseSurface = Color(0xFF14111B)
            baseLow = Color(0xFF1C1826)
            baseHigh = Color(0xFF272235)
            baseHighest = Color(0xFF322C42)
            onSurface = Color(0xFFE8E1F5)
            onSurfaceVariant = Color(0xFFC9BBE0)
            accent = Color(0xFF8B5CF6)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFF7C3AED)
            onPrimaryContainer = Color(0xFFF5F3FF)
            tertiary = Color(0xFFA78BFA)
            outlineVariant = Color(0xFF463D5C)
        }
        InstrumentPalette.MONOCHROME -> {
            baseSurface = Color(0xFF111113)
            baseLow = Color(0xFF19191C)
            baseHigh = Color(0xFF252529)
            baseHighest = Color(0xFF303036)
            onSurface = Color(0xFFF4F4F5)
            onSurfaceVariant = Color(0xFFC4C4CC)
            accent = Color(0xFFFFFFFF)
            onAccent = Color(0xFF111113)
            primaryContainer = Color(0xFF3F3F46)
            onPrimaryContainer = Color(0xFFFFFFFF)
            tertiary = Color(0xFFD4D4D8)
            outlineVariant = Color(0xFF4A4A52)
        }
    }

    val canvas = if (isAmoled) AmoledSurface else baseSurface
    val cardLow = if (isAmoled) AmoledContainerLow else baseLow
    val cardHigh = if (isAmoled) AmoledContainerHigh else baseHigh
    val cardHighest = if (isAmoled) AmoledContainerHighest else baseHighest
    val finalOnSurface = if (highContrast) Color.White else onSurface
    val finalMuted = if (highContrast) onSurface.copy(alpha = 0.88f) else onSurfaceVariant
    val finalOutline = if (highContrast) finalOnSurface.copy(alpha = 0.52f) else outlineVariant

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accent.copy(alpha = 0.88f),
        onSecondary = onAccent,
        secondaryContainer = cardHighest,
        onSecondaryContainer = finalOnSurface,
        tertiary = tertiary,
        onTertiary = Color(0xFF1C1300),
        background = canvas,
        onBackground = finalOnSurface,
        surface = canvas,
        onSurface = finalOnSurface,
        surfaceVariant = cardHigh,
        onSurfaceVariant = finalMuted,
        surfaceContainerLowest = if (isAmoled) Color.Black else canvas,
        surfaceContainerLow = cardLow,
        surfaceContainer = cardLow,
        surfaceContainerHigh = cardHigh,
        surfaceContainerHighest = cardHighest,
        outline = if (highContrast) finalOnSurface.copy(alpha = 0.72f) else finalMuted.copy(alpha = 0.6f),
        outlineVariant = finalOutline,
        error = ErrorRed,
        onError = Color.White,
    )

    val ext = InstrumentExtendedColors(
        surfaceCanvas = canvas,
        cardLow = cardLow,
        cardHigh = cardHigh,
        cardHighest = cardHighest,
        onCanvas = finalOnSurface,
        onCanvasMuted = finalMuted,
        accent = accent,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = if (highContrast) 0.24f else 0.14f),
        outlineSubtle = finalOutline,
        success = SuccessGreen,
        warning = WarningAmber,
        danger = ErrorRed,
        ringMajorTick = if (highContrast) Color.White else finalOnSurface.copy(alpha = 0.85f),
        ringMinorTick = if (highContrast) finalOnSurface.copy(alpha = 0.55f) else finalMuted.copy(alpha = 0.42f),
        highContrast = highContrast,
        isDark = true,
    )
    return colorScheme to ext
}

private fun buildLightPalette(
    palette: InstrumentPalette,
    highContrast: Boolean,
): Pair<ColorScheme, InstrumentExtendedColors> {
    val baseSurface: Color
    val baseLow: Color
    val baseHigh: Color
    val baseHighest: Color
    val onSurface: Color
    val onSurfaceVariant: Color
    val accent: Color
    val onAccent: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val outlineVariant: Color

    when (palette) {
        InstrumentPalette.VERMILION -> {
            baseSurface = Color(0xFFFDF8FD)
            baseLow = Color(0xFFF7F2F8)
            baseHigh = Color(0xFFEBE7EC)
            baseHighest = Color(0xFFE5E1E7)
            onSurface = Color(0xFF1C1B1F)
            onSurfaceVariant = Color(0xFF5B403B)
            accent = Color(0xFFD9381E)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFFD9381E)
            onPrimaryContainer = Color(0xFFFFFCFF)
            outlineVariant = Color(0xFFE4BEB6)
        }
        InstrumentPalette.BOTANICAL -> {
            baseSurface = Color(0xFFF5FAF6)
            baseLow = Color(0xFFECF4ED)
            baseHigh = Color(0xFFE0ECE2)
            baseHighest = Color(0xFFD5E4D8)
            onSurface = Color(0xFF121C14)
            onSurfaceVariant = Color(0xFF3D4F41)
            accent = Color(0xFF1D6B31)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFF266D36)
            onPrimaryContainer = Color(0xFFFFFFFF)
            outlineVariant = Color(0xFFB9CCB9)
        }
        InstrumentPalette.COBALT -> {
            baseSurface = Color(0xFFF5F8FC)
            baseLow = Color(0xFFECF2F9)
            baseHigh = Color(0xFFE0E9F4)
            baseHighest = Color(0xFFD5E1EF)
            onSurface = Color(0xFF101824)
            onSurfaceVariant = Color(0xFF3D4C61)
            accent = Color(0xFF1D4ED8)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFF1D4ED8)
            onPrimaryContainer = Color(0xFFFFFFFF)
            outlineVariant = Color(0xFFBCCADF)
        }
        InstrumentPalette.TERRACOTTA -> {
            baseSurface = Color(0xFFFCF7F4)
            baseLow = Color(0xFFF7EFEA)
            baseHigh = Color(0xFFEFE3DC)
            baseHighest = Color(0xFFE7D8CF)
            onSurface = Color(0xFF211510)
            onSurfaceVariant = Color(0xFF594338)
            accent = Color(0xFFB83B0A)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFFC2410C)
            onPrimaryContainer = Color(0xFFFFFFFF)
            outlineVariant = Color(0xFFD8C2B6)
        }
        InstrumentPalette.ULTRAVIOLET -> {
            baseSurface = Color(0xFFF9F6FD)
            baseLow = Color(0xFFF1ECF9)
            baseHigh = Color(0xFFE7DFF4)
            baseHighest = Color(0xFFDDD2EF)
            onSurface = Color(0xFF1B1426)
            onSurfaceVariant = Color(0xFF4D3F66)
            accent = Color(0xFF6D28D9)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFF6D28D9)
            onPrimaryContainer = Color(0xFFFFFFFF)
            outlineVariant = Color(0xFFCBBFE0)
        }
        InstrumentPalette.MONOCHROME -> {
            baseSurface = Color(0xFFF8F8FA)
            baseLow = Color(0xFFF0F0F4)
            baseHigh = Color(0xFFE5E5EA)
            baseHighest = Color(0xFFDADAE0)
            onSurface = Color(0xFF111113)
            onSurfaceVariant = Color(0xFF484852)
            accent = Color(0xFF18181B)
            onAccent = Color(0xFFFFFFFF)
            primaryContainer = Color(0xFF27272A)
            onPrimaryContainer = Color(0xFFFFFFFF)
            outlineVariant = Color(0xFFC6C6D0)
        }
    }

    val finalOnSurface = if (highContrast) Color.Black else onSurface
    val finalMuted = if (highContrast) Color(0xFF222226) else onSurfaceVariant
    val finalOutline = if (highContrast) Color(0xFF333338) else outlineVariant

    val colorScheme = lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = baseHighest,
        onSecondaryContainer = finalOnSurface,
        tertiary = WarningAmber,
        onTertiary = Color.White,
        background = baseSurface,
        onBackground = finalOnSurface,
        surface = baseSurface,
        onSurface = finalOnSurface,
        surfaceVariant = baseHigh,
        onSurfaceVariant = finalMuted,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = baseLow,
        surfaceContainer = baseLow,
        surfaceContainerHigh = baseHigh,
        surfaceContainerHighest = baseHighest,
        outline = finalOutline,
        outlineVariant = finalOutline,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
    )

    val ext = InstrumentExtendedColors(
        surfaceCanvas = baseSurface,
        cardLow = baseLow,
        cardHigh = baseHigh,
        cardHighest = baseHighest,
        onCanvas = finalOnSurface,
        onCanvasMuted = finalMuted,
        accent = accent,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = if (highContrast) 0.18f else 0.12f),
        outlineSubtle = finalOutline,
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        danger = Color(0xFFBA1A1A),
        ringMajorTick = finalOnSurface,
        ringMinorTick = if (highContrast) finalOnSurface.copy(alpha = 0.6f) else finalMuted.copy(alpha = 0.42f),
        highContrast = highContrast,
        isDark = false,
    )
    return colorScheme to ext
}
