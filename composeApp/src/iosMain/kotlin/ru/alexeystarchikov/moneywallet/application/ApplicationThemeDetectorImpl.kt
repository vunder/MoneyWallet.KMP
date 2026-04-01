package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector

class ApplicationThemeDetectorImpl : ApplicationThemeDetector {
    override val isDark: Flow<Boolean> = IOSThemeDetector.isDarkFlow
}

object IOSThemeDetector {
    private val flow = MutableSharedFlow<Boolean>(1)

    fun setIsDark(value: Boolean) {
        flow.tryEmit(value)
    }

    val isDarkFlow = flow.distinctUntilChanged()
}
