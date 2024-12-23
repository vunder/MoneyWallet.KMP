package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

@Stable
class MainViewModel(
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    authWrapper: AuthLayerWrapper
) : ViewModel() {

    val syncEnabled = syncPreferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    val authState  = authWrapper.state
    val authUserId = authWrapper.userId
    val authHeader = authWrapper.authHeader

    val isRussian get() = appPreferenceAccessor.isRussian
}
