package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface ApplicationThemeDetector {
    val isDark: Flow<Boolean?>
}
