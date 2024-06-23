package ru.alexeystarchikov.moneywallet.main_screen.application

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper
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

    var onReceiptInfo: ((ReceiptInfo) -> Unit)? = null

    init {
        EventsReceiver().subscribe<ReceiptInfo> {
            Log.d("", "Receipt info from MainViewModel")
            onReceiptInfo?.invoke(it)
        }
    }
}
