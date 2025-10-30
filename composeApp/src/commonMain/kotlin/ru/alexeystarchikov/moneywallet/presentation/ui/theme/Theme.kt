package ru.alexeystarchikov.moneywallet.presentation.ui.theme

import androidx.compose.runtime.Composable

@Composable
expect fun AppTheme(
    useDarkTheme: Boolean? = null,// isSystemInDarkTheme(),
    useDynamicColor: Boolean? = null,
    content: @Composable () -> Unit
)
