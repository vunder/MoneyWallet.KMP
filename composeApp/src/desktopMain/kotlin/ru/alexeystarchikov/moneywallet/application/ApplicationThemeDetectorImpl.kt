package ru.alexeystarchikov.moneywallet.application

import com.jthemedetecor.OsThemeDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector

class ApplicationThemeDetectorImpl : ApplicationThemeDetector {
    private val flow = MutableSharedFlow<Boolean?>(1)

    override val isDark: Flow<Boolean?> = flow.asSharedFlow()

    init {
        val detector = OsThemeDetector.getDetector()
        val scope = CoroutineScope(Dispatchers.Default)
        detector.registerListener { isDark ->
            scope.launch {
                flow.emit(isDark)
            }
        }
        scope.launch {
            flow.emit(detector.isDark)
        }
    }
}
