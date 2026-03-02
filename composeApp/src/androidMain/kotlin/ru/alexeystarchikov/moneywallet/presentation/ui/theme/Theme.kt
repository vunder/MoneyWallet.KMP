package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import android.os.Build
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders

@Composable
actual fun AppTheme(
    useDarkTheme: Boolean?,// isSystemInDarkTheme(),
    useDynamicColor: Boolean?,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = useDarkTheme ?: isSystemInDarkTheme()
    val dynamicColor = (useDynamicColor ?: true) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = when {
        dynamicColor && isDark -> dynamicDarkColorScheme(context)
        dynamicColor && !isDark -> dynamicLightColorScheme(context)
        isDark -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (context as? FragmentActivity)?.window?.let { window ->
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    window.statusBarColor = colors.primary.toArgb()
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    insetsController.isAppearanceLightStatusBars = isDark
                    insetsController.isAppearanceLightNavigationBars = isDark
                }
            }
        }
    }

    customColors = if (!isDark) {
        customLightColors
    } else {
        customDarkColors
    }

    val transition = updateTransition(
        targetState = isDark,
        label = "theme_transition"
    )
    val animatedColors = colors.copy(
        primary = transition.animateColor(
            transitionSpec = { tween(600, easing = FastOutSlowInEasing) },
            label = "primary"
        ) { isDark ->
            if (isDark) DarkColors.primary else LightColors.primary
//            colors.primary
        }.value,
        // Animate other colors similarly...
        surface = transition.animateColor(
            transitionSpec = { tween(600, easing = FastOutSlowInEasing) },
            label = "surface"
        ) { isDark ->
            if (isDark) DarkColors.surface else LightColors.surface
//            colors.surface
        }.value,
        onSurface = transition.animateColor(
            transitionSpec = { tween(600, easing = FastOutSlowInEasing) },
            label = "onSurface"
        ) { isDark ->
            if (isDark) DarkColors.onSurface else LightColors.onSurface
//            colors.onSurface
        }.value
    )

    MaterialTheme(
        colorScheme = animatedColors,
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
