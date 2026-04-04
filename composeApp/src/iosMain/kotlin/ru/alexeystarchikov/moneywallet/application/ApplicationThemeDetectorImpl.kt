package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector

class ApplicationThemeDetectorImpl : ApplicationThemeDetector {
    override val isDark: Flow<Boolean> = IOSThemeDetector.isDarkFlow
}

object IOSThemeDetector {
    private val flow = MutableSharedFlow<Boolean>(1)

    fun setIsDark(value: Boolean) = CoroutineScope(Dispatchers.Default).launch {
        flow.emit(value)
    }

    val isDarkFlow = flow.distinctUntilChanged()
}
