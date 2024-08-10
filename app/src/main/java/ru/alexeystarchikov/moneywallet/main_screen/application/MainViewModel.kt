package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Inject
import javax.inject.Named

@Stable
@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper,
    private val tracer: AppTracer,
    private val screenLogger: ScreenLogger
) : ViewModel() {

    val syncEnabled = preferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.syncEnabled)
    val authState get() = authWrapper.state
    val authUserId get() = authWrapper.userId
    val authHeader get() = authWrapper.authHeader

    val proVersionStatus
        get() = preferenceAccessor.proVersionStatusFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.proVersionStatus
        )
    val isProVersion
        get() = preferenceAccessor.isProVersionFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.isProVersion
        )
    val isRussian get() = preferenceAccessor.isRussian

    fun traceScreen(screenName: String) {
        screenLogger.pageStart(screenName, screenName)
        tracer.event("Navigation", mapOf("screen" to screenName))
    }
}
