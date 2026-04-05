package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.models.Theme

class ApplicationThemeDetectorImpl : ApplicationThemeDetector {
    override val isDark: Flow<Boolean> = AndroidThemeDetector.isDarkFlow
}

object AndroidThemeDetector {
    private val flow = MutableSharedFlow<Boolean>(1)

    fun setIsDark(value: Boolean) = CoroutineScope(Dispatchers.Default).launch {
        flow.emit(value)
    }

    val isDarkFlow = flow.distinctUntilChanged()
}
