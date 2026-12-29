package com.ironvault.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val ColorOnDarkError = androidx.compose.ui.graphics.Color(0xFF2B0812)

private val MidnightColorScheme = darkColorScheme(
    primary = CyanTealPrimary,
    onPrimary = OnCyanTeal,
    primaryContainer = CyanTealContainer,
    onPrimaryContainer = CyanTealBright,
    secondary = SlateSecondary,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = IvoryText,
    tertiary = AmberWarning,
    onTertiary = ObsidianBackground,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberWarning,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceRaised,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceRaised,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorderStrong,
    outlineVariant = ObsidianBorder,
    error = CrimsonDanger,
    onError = ColorOnDarkError,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonDanger
)

private val PorcelainColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightPrimaryBright,
    secondary = LightTextSecondary,
    onSecondary = LightSurfaceRaised,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightText,
    tertiary = LightAmber,
    onTertiary = LightSurfaceRaised,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = LightAmber,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurfaceRaised,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceRaised,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightBorder,
    outline = LightBorderStrong,
    outlineVariant = LightBorder,
    error = LightDanger,
    onError = LightSurfaceRaised,
    errorContainer = LightDangerContainer,
    onErrorContainer = LightDanger
)

val VaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalVaultColors = staticCompositionLocalOf { DarkVaultExtendedColors }

object VaultTheme {
    val extended: VaultExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVaultColors.current
}

@Composable
fun IronVaultTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MidnightColorScheme else PorcelainColorScheme
    val extended = if (darkTheme) DarkVaultExtendedColors else LightVaultExtendedColors
    CompositionLocalProvider(LocalVaultColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VaultShapes,
            content = content
        )
    }
}
