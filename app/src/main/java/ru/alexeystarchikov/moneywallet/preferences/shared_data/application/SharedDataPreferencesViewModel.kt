package ru.alexeystarchikov.moneywallet.preferences.shared_data.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class SharedDataPreferencesViewModel @Inject constructor(
    private val wrapper: CloudService,
    private val preferenceAccessor: SharedDataPreferenceAccessor
) : ViewModel() {
    suspend fun init() = wrapper.init()

    suspend fun signOut() = wrapper.signOut()

    suspend fun getAvailableSubscribers(): List<String> {
        init()
        return wrapper.getSubscribers()
    }

    val enabled
        get() = preferenceAccessor.enabledFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.enabled
        )

    fun setEnabled(value: Boolean) {
        preferenceAccessor.enabled = value
    }

    val deviceName
        get() = preferenceAccessor.deviceNameFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.deviceName
        )

    fun setDeviceName(value: String) {
        preferenceAccessor.deviceName = value
    }

    val subscribers
        get() = preferenceAccessor.subscribersFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.subscribers
        )

    fun setSubscribers(value: List<String>) {
        preferenceAccessor.subscribers = value
    }

    val useWifi
        get() = preferenceAccessor.wifiOnlyFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.wifiOnly
        )

    fun setUseWifi(value: Boolean) {
        preferenceAccessor.wifiOnly = value
    }
}
