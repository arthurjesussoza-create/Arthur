package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentPreset(val key: String, val label: String) {
    NEON_BLUE("neon_blue", "Azul Neon"),
    CYBER_CYAN("cyber_cyan", "Ciano Cyber"),
    DEEP_INDIGO("deep_indigo", "Índigo Quântico");

    companion object {
        fun fromKey(key: String): AccentPreset =
            entries.firstOrNull { it.key == key } ?: NEON_BLUE
    }
}

@Immutable
data class RatExtraColors(
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val online: Color,
    val warning: Color,
    val concept: Color,
    val holoGrid: Color,
)

val LocalRatColors = staticCompositionLocalOf {
    RatExtraColors(
        glowPrimary = NeonCyan,
        glowSecondary = ElectricAzure,
        glassSurface = ObsidianSurfaceContainer.copy(alpha = 0.68f),
        glassBorder = NeonCyan.copy(alpha = 0.28f),
        online = StatusOnline,
        warning = StatusWarning,
        concept = StatusConcept,
        holoGrid = NeonCyan.copy(alpha = 0.06f),
    )
}

private val RatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RatOsTheme(
    accentPreset: AccentPreset = AccentPreset.NEON_BLUE,
    content: @Composable () -> Unit,
) {
    val primary = when (accentPreset) {
        AccentPreset.NEON_BLUE -> NeonCyan
        AccentPreset.CYBER_CYAN -> CyberMint
        AccentPreset.DEEP_INDIGO -> IndigoPulse
    }
    val secondary = when (accentPreset) {
        AccentPreset.NEON_BLUE -> ElectricAzure
        AccentPreset.CYBER_CYAN -> CyberTeal
        AccentPreset.DEEP_INDIGO -> IndigoElectric
    }
    val tertiary = when (accentPreset) {
        AccentPreset.NEON_BLUE -> HoloIce
        AccentPreset.CYBER_CYAN -> CyberIce
        AccentPreset.DEEP_INDIGO -> IndigoIce
    }
    val primaryContainer = when (accentPreset) {
        AccentPreset.NEON_BLUE -> NeonDeepBlue
        AccentPreset.CYBER_CYAN -> CyberDeep
        AccentPreset.DEEP_INDIGO -> IndigoDeep
    }

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = ObsidianVoid,
        primaryContainer = primaryContainer,
        onPrimaryContainer = HoloWhite,
        secondary = secondary,
        onSecondary = HoloWhite,
        secondaryContainer = ObsidianSurfaceHigh,
        onSecondaryContainer = tertiary,
        tertiary = tertiary,
        onTertiary = ObsidianVoid,
        background = ObsidianVoid,
        onBackground = HoloWhite,
        surface = ObsidianSurface,
        onSurface = HoloWhite,
        surfaceVariant = ObsidianSurfaceContainer,
        onSurfaceVariant = HoloMist,
        surfaceContainerLowest = ObsidianVoid,
        surfaceContainerLow = ObsidianSurfaceLow,
        surfaceContainer = ObsidianSurfaceContainer,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = ObsidianSurfaceHighest,
        outline = HoloOutline,
        outlineVariant = HoloOutlineVariant,
        error = StatusError,
        onError = ObsidianVoid,
        errorContainer = StatusErrorContainer,
        onErrorContainer = HoloWhite,
    )

    val extraColors = RatExtraColors(
        glowPrimary = primary,
        glowSecondary = secondary,
        glassSurface = ObsidianSurfaceContainer.copy(alpha = 0.68f),
        glassBorder = primary.copy(alpha = 0.28f),
        online = StatusOnline,
        warning = StatusWarning,
        concept = StatusConcept,
        holoGrid = primary.copy(alpha = 0.055f),
    )

    CompositionLocalProvider(LocalRatColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RatOsTypography,
            shapes = RatShapes,
            content = content,
        )
    }
}
