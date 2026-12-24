package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AetherAccent

val AetherShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

fun accentColorsFor(accent: AetherAccent): Triple<Color, Color, Color> = when (accent) {
    AetherAccent.AURORA -> Triple(AuroraPrimary, AuroraSecondary, AuroraTertiary)
    AetherAccent.AMBER -> Triple(AmberPrimary, AmberSecondary, AmberTertiary)
    AetherAccent.EMERALD -> Triple(EmeraldPrimary, EmeraldSecondary, EmeraldTertiary)
    AetherAccent.CRIMSON -> Triple(CrimsonPrimary, CrimsonSecondary, CrimsonTertiary)
    AetherAccent.VIOLET -> Triple(VioletPrimary, VioletSecondary, VioletTertiary)
}

@Composable
fun AetherTheme(
    accent: AetherAccent = AetherAccent.AURORA,
    content: @Composable () -> Unit
) {
    val (primary, secondary, tertiary) = accentColorsFor(accent)
    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = ObsidianVoid,
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = InkPrimary,
        secondary = secondary,
        onSecondary = ObsidianVoid,
        secondaryContainer = secondary.copy(alpha = 0.16f),
        onSecondaryContainer = InkPrimary,
        tertiary = tertiary,
        onTertiary = ObsidianVoid,
        background = ObsidianVoid,
        onBackground = InkPrimary,
        surface = ObsidianBase,
        onSurface = InkPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = InkSecondary,
        surfaceContainerLowest = ObsidianVoid,
        surfaceContainerLow = ObsidianBase,
        surfaceContainer = ObsidianSurface,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = ObsidianSurfaceHighest,
        outline = GlassStroke,
        outlineVariant = Color(0x18FFFFFF),
        error = StatusBad,
        onError = ObsidianVoid
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AetherTypography,
        shapes = AetherShapes,
        content = content
    )
}
