package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
actual fun AppTheme(
    useDarkTheme: Boolean?,// isSystemInDarkTheme(),
    useDynamicColor: Boolean?,
    content: @Composable () -> Unit
) {
    val isDark = useDarkTheme ?: isSystemInDarkTheme()
    val colors = when {
        isDark -> DarkColors
        else -> LightColors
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
