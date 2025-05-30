package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

@Stable
class MainViewModel(
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    analyticsPreferenceAccessor: AnalyticsPreferenceAccessor,
    syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val authWrapper: AuthLayerWrapper,
    private val appAnalytics: AppAnalytics,
    private val syncStatusProvider: SynchronizationStatusProvider,
    appRateStorage: AppRateStorage,
    appRate: AppRate
) : ViewModel() {
    private var sendAnalytics = false

    val syncEnabled = syncPreferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    val authState = authWrapper.state

    val isRussian get() = appPreferenceAccessor.isRussian

    fun trackScreen(screen: String) {
        if (sendAnalytics && screen.isNotBlank()) {
            appAnalytics.trackScreen(screen)
        }
    }

    val syncInProgress = syncStatusProvider.syncInProgress

    fun launchSync(onAlreadyRunning: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        if (syncStatusProvider.isRunning)
            onAlreadyRunning()

        authWrapper.initialize()
        syncStatusProvider.manualLaunch(authWrapper.userId, authWrapper.authHeader)
    }

    val everAskedForTracking = analyticsPreferenceAccessor.everAskedForTracking

    val shouldShowAppRateDialog = appRateStorage.changesFlow.map { appRate.shouldShowRateDialog() }

    init {
        viewModelScope.launch {
            analyticsPreferenceAccessor.sendAnalyticsFlow.collect {
                sendAnalytics = it
            }
        }
    }
}
