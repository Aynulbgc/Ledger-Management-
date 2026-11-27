package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerSemanticColors(
    val emerald: Color = EmeraldPrimary,
    val emeraldBright: Color = EmeraldBright,
    val emeraldContainer: Color = EmeraldContainerDark,
    val emeraldBorder: Color = EmeraldSurface,
    val rose: Color = RosePrimary,
    val roseBright: Color = RoseBright,
    val roseContainer: Color = RoseContainerDark,
    val roseBorder: Color = RoseSurface,
    val amber: Color = AmberWarning,
    val amberBright: Color = AmberBright,
    val amberContainer: Color = AmberContainerDark,
    val sky: Color = SkyInfo,
    val skyContainer: Color = SkyContainerDark,
    val cardSurface: Color = ObsidianSurfaceContainer,
    val elevatedSurface: Color = ObsidianSurfaceElevated,
    val borderSubtle: Color = ObsidianBorder,
    val textMuted: Color = TextMuted,
)

val LocalLedgerColors = staticCompositionLocalOf { LedgerSemanticColors() }

private val LedgerDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF022C22),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldBright,
    secondary = SkyInfo,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = SkyContainerDark,
    onSecondaryContainer = SkyInfo,
    tertiary = AmberWarning,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberBright,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = Color(0xFF223049),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E293B),
    error = RosePrimary,
    onError = Color.White,
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseBright,
)

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object SheetLedgerThemeExtras {
    val colors: LedgerSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLedgerColors.current
}

@Composable
fun SheetLedgerTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLedgerColors provides LedgerSemanticColors()) {
        MaterialTheme(
            colorScheme = LedgerDarkColorScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}
