package com.am.passwordtester.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AmDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = TextPrimary,
    secondary = CyanTelemetry,
    onSecondary = ObsidianBlack,
    secondaryContainer = NavySurfaceHighlight,
    onSecondaryContainer = CyanTelemetry,
    tertiary = EmeraldVerified,
    onTertiary = ObsidianBlack,
    tertiaryContainer = EmeraldSurface,
    onTertiaryContainer = EmeraldVerified,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceElevated,
    surfaceContainerHighest = NavySurfaceHighlight,
    outline = SlateBorderStrong,
    outlineVariant = SlateBorder,
    error = CrimsonError,
    onError = TextPrimary,
    errorContainer = CrimsonSurface,
    onErrorContainer = CrimsonError,
)

val AmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AmPasswordTesterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AmDarkColorScheme,
        typography = AmTypography,
        shapes = AmShapes,
        content = content
    )
}
