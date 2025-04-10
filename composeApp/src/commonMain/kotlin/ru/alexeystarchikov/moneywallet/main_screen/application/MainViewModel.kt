package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

@Stable
class MainViewModel(
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    analyticsPreferenceAccessor: AnalyticsPreferenceAccessor,
    syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    authWrapper: AuthLayerWrapper,
    private val appAnalytics: AppAnalytics
) : ViewModel() {
    private var sendAnalytics = false

    val syncEnabled = syncPreferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    val authState  = authWrapper.state
    val authUserId = authWrapper.userId
    val authHeader = authWrapper.authHeader

    val isRussian get() = appPreferenceAccessor.isRussian

    fun trackScreen(screen: String) {
        if (sendAnalytics && screen.isNotBlank()) {
            appAnalytics.trackScreen(screen)
        }
    }

    init {
        viewModelScope.launch {
            analyticsPreferenceAccessor.sendAnalyticsFlow.collect {
                sendAnalytics = it
            }
        }
    }
}
