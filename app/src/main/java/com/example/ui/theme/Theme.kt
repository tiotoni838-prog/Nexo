package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AetherDarkColorScheme = darkColorScheme(
    primary = AetherAccent,
    onPrimary = AetherBg,
    primaryContainer = AetherAccentContainer,
    onPrimaryContainer = OnAetherAccentContainer,
    secondary = AetherIndigo,
    onSecondary = AetherBg,
    secondaryContainer = AetherIndigoContainer,
    onSecondaryContainer = OnAetherIndigoContainer,
    tertiary = AetherEmerald,
    onTertiary = AetherBg,
    background = AetherBg,
    onBackground = AetherInk,
    surface = AetherSurface,
    onSurface = AetherInk,
    surfaceVariant = AetherCard,
    onSurfaceVariant = AetherInkSecondary,
    surfaceContainerLow = AetherSurface,
    surfaceContainer = AetherCard,
    surfaceContainerHigh = AetherCardElevated,
    outline = AetherBorder,
    outlineVariant = AetherBorder,
    error = AetherCrimson,
    onError = AetherBg,
)

private val AetherShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AetherStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AetherDarkColorScheme,
        typography = StudioTypography,
        shapes = AetherShapes,
        content = content,
    )
}

@Composable
fun CreatorForgeTheme(
    content: @Composable () -> Unit,
) {
    AetherStudioTheme(content = content)
}
