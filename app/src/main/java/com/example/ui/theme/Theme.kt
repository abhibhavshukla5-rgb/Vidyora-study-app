package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LearnLightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = PureWhite,
    primaryContainer = LavenderSurface,
    onPrimaryContainer = MidnightNavy,
    secondary = ElectricViolet,
    onSecondary = PureWhite,
    secondaryContainer = SoftLavender,
    onSecondaryContainer = MidnightNavy,
    tertiary = SuccessGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessSoft,
    onTertiaryContainer = MidnightNavy,
    background = SoftLavender,
    onBackground = MidnightNavy,
    surface = PureWhite,
    onSurface = MidnightNavy,
    surfaceVariant = NeutralGrey,
    onSurfaceVariant = MutedSlate,
    outline = BorderGrey,
    error = CrimsonRed,
    onError = PureWhite,
    errorContainer = RedSoft,
    onErrorContainer = CrimsonRed
)

private val LearnDarkColorScheme = darkColorScheme(
    primary = LuxuryIndigo,
    onPrimary = PureWhite,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = LuxuryTextPrimary,
    secondary = LuxuryViolet,
    onSecondary = PureWhite,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = LuxuryTextPrimary,
    tertiary = LuxuryEmerald,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = LuxuryTextPrimary,
    surface = ObsidianSurface,
    onSurface = LuxuryTextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = LuxuryTextSecondary,
    outline = GlassStroke,
    error = LuxuryRose,
    onError = PureWhite
)

private val ControlLuxuryDarkColorScheme = darkColorScheme(
    primary = LuxuryEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = LuxuryEmerald,
    secondary = LuxuryIndigo,
    onSecondary = PureWhite,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = LuxuryTextPrimary,
    tertiary = LuxuryViolet,
    onTertiary = PureWhite,
    background = ObsidianBg,
    onBackground = LuxuryTextPrimary,
    surface = ObsidianSurface,
    onSurface = LuxuryTextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = LuxuryTextSecondary,
    outline = GlassStroke,
    error = LuxuryRose,
    onError = PureWhite
)

@Composable
fun VidyoraLearnTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) LearnDarkColorScheme else LearnLightColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = VidyoraTypography,
        content = content
    )
}

@Composable
fun VidyoraControlTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ControlLuxuryDarkColorScheme,
        typography = VidyoraTypography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    VidyoraLearnTheme(darkTheme = darkTheme, content = content)
}
