package com.ogtshadow.voidwisplauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape

private val VoidWispColorScheme = darkColorScheme(
    primary = LauncherColors.textPrimary,
    onPrimary = LauncherColors.background,
    secondary = LauncherColors.textSecondary,
    onSecondary = LauncherColors.background,
    tertiary = LauncherColors.textSecondary,
    onTertiary = LauncherColors.background,
    background = LauncherColors.background,
    onBackground = LauncherColors.textPrimary,
    surface = LauncherColors.surface,
    onSurface = LauncherColors.textPrimary,
    surfaceVariant = LauncherColors.surface,
    onSurfaceVariant = LauncherColors.textSecondary,
    outline = LauncherColors.divider,
    outlineVariant = LauncherColors.divider,
    error = LauncherColors.error,
    onError = LauncherColors.background,
    inverseSurface = LauncherColors.surface,
    inverseOnSurface = LauncherColors.textPrimary,
    inversePrimary = LauncherColors.textPrimary,
    surfaceTint = LauncherColors.surface,
    surfaceDim = LauncherColors.background,
    surfaceBright = LauncherColors.surface,
    surfaceContainerLowest = LauncherColors.background,
    surfaceContainerLow = LauncherColors.surface,
    surfaceContainer = LauncherColors.surface,
    surfaceContainerHigh = LauncherColors.surface,
    surfaceContainerHighest = LauncherColors.surface
)

private val VoidWispTypography = Typography(
    displayLarge = LauncherTypography.clock,
    displayMedium = LauncherTypography.title,
    displaySmall = LauncherTypography.title,
    headlineLarge = LauncherTypography.title,
    headlineMedium = LauncherTypography.title,
    headlineSmall = LauncherTypography.title,
    titleLarge = LauncherTypography.title,
    titleMedium = LauncherTypography.body,
    titleSmall = LauncherTypography.label,
    bodyLarge = LauncherTypography.appName,
    bodyMedium = LauncherTypography.body,
    bodySmall = LauncherTypography.label,
    labelLarge = LauncherTypography.label,
    labelMedium = LauncherTypography.label,
    labelSmall = LauncherTypography.label
)

private val VoidWispShapes = Shapes(
    extraSmall = RoundedCornerShape(LauncherDimensions.menuCornerRadius),
    small = RoundedCornerShape(LauncherDimensions.menuCornerRadius),
    medium = RoundedCornerShape(LauncherDimensions.menuCornerRadius),
    large = RoundedCornerShape(LauncherDimensions.dialogCornerRadius),
    extraLarge = RoundedCornerShape(LauncherDimensions.dialogCornerRadius)
)

@Composable
fun VoidWispTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoidWispColorScheme,
        typography = VoidWispTypography,
        shapes = VoidWispShapes,
        content = content
    )
}
