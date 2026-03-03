package ru.alexeystarchikov.moneywallet.application

import com.jthemedetecor.OsThemeDetector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector

class ApplicationThemeDetectorImpl : ApplicationThemeDetector {
    private val flow = MutableSharedFlow<Boolean?>(1)

    override val isDark: Flow<Boolean?> = flow.asSharedFlow()

    init {
        val detector = OsThemeDetector.getDetector()
        detector.registerListener { isDark ->
            flow.tryEmit(isDark)
        }
        flow.tryEmit(detector.isDark)
    }
}
