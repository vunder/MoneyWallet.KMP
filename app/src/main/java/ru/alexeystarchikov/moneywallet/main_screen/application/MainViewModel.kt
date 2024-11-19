package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Named

@Stable
class MainViewModel(
    private val preferenceAccessor: PreferenceAccessor,
    syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper,
    private val tracer: AppTracer,
    private val screenLogger: ScreenLogger
) : ViewModel() {

    val syncEnabled = syncPreferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, syncPreferenceAccessor.syncEnabled)
    val authState  = authWrapper.state
    val authUserId = authWrapper.userId
    val authHeader = authWrapper.authHeader

    val proVersionStatus = preferenceAccessor.proVersionStatusFlow.stateIn(
        viewModelScope,
        SharingStarted.Lazily,
        preferenceAccessor.proVersionStatus
    )
    val isRussian get() = preferenceAccessor.isRussian

    fun traceScreen(screenName: String) {
        screenLogger.pageStart(screenName, screenName)
        tracer.event("Navigation", mapOf("screen" to screenName))
    }
}
