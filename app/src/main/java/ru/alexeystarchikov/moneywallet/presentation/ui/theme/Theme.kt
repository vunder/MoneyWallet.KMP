package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper


private val LightColors = lightColorScheme(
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


private val DarkColors = darkColorScheme(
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

private val customLightColors = CustomColorScheme(
    colorAccent = Color(0xFF2196F3),
    colorAccentLight = Color(0x7F2196F3),
    amountPositiveColor = Color(0xFF33AA00),
    amountPositive1Color = Color(0x4F33AA00),
    amountNegativeColor = Color(0xFFFF4200),
    amountNegative1Color = Color(0x4FFF4200),
    amountTransferColor = Color(0xFF0000FF),
    todayColor = Color(0xFFFFA500),
    accountNegativeBalanceColor = Color(0XFFF56E74),
    accountPositiveBalanceColor = Color(0XFF808080)
)

private val customDarkColors = CustomColorScheme(
    colorAccent = Color(0xFF2196F3),
    colorAccentLight = Color(0xAF2196F3),
    amountPositiveColor = Color(0xFF1EB980),
    amountPositive1Color = Color(0x4F1EB980),
    amountNegativeColor = Color(0xFFFF6859),
    amountNegative1Color = Color(0x4FFF6859),
    amountTransferColor = Color(0xFF72DEFF),
    todayColor = Color(0xFFFFCA7F),
    accountNegativeBalanceColor = Color(0XFFfb989c),
    accountPositiveBalanceColor = Color(0XFF808080)
)

var customColors = customLightColors

@Composable
fun AppTheme(
    useDarkTheme: Boolean = AppThemeHelper.isDarkTheme(),// isSystemInDarkTheme(),
    useDynamicColor: Boolean = AppThemeHelper.useDynamicColor(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicColor = useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = when {
        dynamicColor && useDarkTheme -> dynamicDarkColorScheme(context)
        dynamicColor && !useDarkTheme -> dynamicLightColorScheme(context)
        useDarkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (context as? FragmentActivity)?.window?.let { window ->
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    window.statusBarColor = colors.primary.toArgb()
                    WindowCompat
                        .getInsetsController(window, view)
                        .isAppearanceLightStatusBars = useDarkTheme
                }
            }
        }
    }

    customColors = if (!useDarkTheme) {
        customLightColors
    } else {
        customDarkColors
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}

@Composable
fun GlanceWidgetTheme(content: @Composable () -> Unit) {
    GlanceTheme(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            GlanceTheme.colors
        else
            ColorProviders(light = LightColors, dark = DarkColors)
    ) {
        content()
    }
}