package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AcademicIndigo,
    onPrimary = OnAcademicIndigo,
    primaryContainer = AcademicIndigoContainer,
    onPrimaryContainer = OnAcademicIndigoContainer,
    secondary = WarmAmber,
    onSecondary = OnAcademicIndigo,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = SageGreen,
    onTertiary = OnAcademicIndigo,
    tertiaryContainer = SageGreenContainer,
    onTertiaryContainer = OnSageGreenContainer,
    error = Terracotta,
    onError = OnAcademicIndigo,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer,
    background = PaperCream,
    onBackground = InkText,
    surface = LinenSurface,
    onSurface = InkText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = OutlineSand,
    outlineVariant = WarmSurfaceVariant,
    surfaceContainerLowest = LinenSurface,
    surfaceContainerLow = PaperCream,
    surfaceContainer = WarmSurfaceVariant,
    surfaceContainerHigh = WarmSurfaceVariant,
    surfaceContainerHighest = OutlineSand,
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftPeriwinkle,
    onPrimary = OnSoftPeriwinkle,
    primaryContainer = DarkIndigoContainer,
    onPrimaryContainer = OnDarkIndigoContainer,
    secondary = WarmGoldDark,
    onSecondary = OnSoftPeriwinkle,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = OnDarkAmberContainer,
    tertiary = MintSageDark,
    onTertiary = OnSoftPeriwinkle,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = OnDarkSageContainer,
    error = SoftCoralDark,
    onError = OnSoftPeriwinkle,
    errorContainer = DarkTerracottaContainer,
    onErrorContainer = OnDarkTerracottaContainer,
    background = SlateInkBg,
    onBackground = ChalkText,
    surface = SlateCardSurface,
    onSurface = ChalkText,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = MutedChalk,
    outline = SlateOutline,
    outlineVariant = SlateSurfaceVariant,
    surfaceContainerLowest = SlateInkBg,
    surfaceContainerLow = SlateCardSurface,
    surfaceContainer = SlateSurfaceVariant,
    surfaceContainerHigh = SlateSurfaceVariant,
    surfaceContainerHighest = SlateOutline,
)

val StudyDeskShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudyDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyDeskTypography,
        shapes = StudyDeskShapes,
        content = content
    )
}
