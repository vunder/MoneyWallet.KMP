package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightColors = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    errorContainer = md_theme_light_errorContainer,
    onError = md_theme_light_onError,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    inverseSurface = md_theme_light_inverseSurface,
    inversePrimary = md_theme_light_inversePrimary,
    surfaceTint = md_theme_light_surfaceTint,
    outlineVariant = md_theme_light_outlineVariant,
    scrim = md_theme_light_scrim,
)

val DarkColors = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    errorContainer = md_theme_dark_errorContainer,
    onError = md_theme_dark_onError,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    inverseSurface = md_theme_dark_inverseSurface,
    inversePrimary = md_theme_dark_inversePrimary,
    surfaceTint = md_theme_dark_surfaceTint,
    outlineVariant = md_theme_dark_outlineVariant,
    scrim = md_theme_dark_scrim,
)

val customLightColors = CustomColorScheme(
    colorAccent = Color(0xFF2196F3),
    colorAccentLight = Color(0x7F2196F3),
    amountPositiveColor = Color(0xFF33AA00),
    amountPositive1Color = Color(0x4F33AA00),
    amountNegativeColor = Color(0xFFFF4200),
    amountNegative1Color = Color(0x4FFF4200),
    amountTransferColor = Color(0xFF0000FF),
    todayColor = Color(0xFFFFA500),
    accountNegativeBalanceColor = Color(0XFFF56E74),
    accountPositiveBalanceColor = Color(0XFF808080),
    dashboardAmountPositiveColor = Color(0xFF2E7D32),
    dashboardAmountNegativeColor = Color(0xFFC2410C),
    dashboardAmountTransferColor = Color(0xFF1565C0)
)

val customDarkColors = CustomColorScheme(
    colorAccent = Color(0xFF2196F3),
    colorAccentLight = Color(0xAF2196F3),
    amountPositiveColor = Color(0xFF4CA584),
    amountPositive1Color = Color(0x4F4CA584),
    amountNegativeColor = Color(0xFFE06A5E),
    amountNegative1Color = Color(0x4FE06A5E),
    amountTransferColor = Color(0xFF72DEFF),
    todayColor = Color(0xFFB07A1E),
    accountNegativeBalanceColor = Color(0XFFD98A8D),
    accountPositiveBalanceColor = Color(0XFF808080),
    dashboardAmountPositiveColor = Color(0xFF66BB6A),
    dashboardAmountNegativeColor = Color(0xFFFB923C),
    dashboardAmountTransferColor = Color(0xFF64B5F6)
)

var customColors = customLightColors
