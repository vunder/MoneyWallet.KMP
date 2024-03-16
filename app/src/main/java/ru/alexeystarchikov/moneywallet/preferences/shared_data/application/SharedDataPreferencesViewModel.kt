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
    private val sharedDataPreferenceAccessor: SharedDataPreferenceAccessor,
) : ViewModel() {
    suspend fun init() = wrapper.init()

    suspend fun getQuota() = wrapper.getQuota()

    suspend fun signOut() = wrapper.signOut()

    suspend fun register() =
        wrapper.init() && wrapper.register(sharedDataPreferenceAccessor.deviceName)

    suspend fun unregister() =
        wrapper.init() && wrapper.unregister(sharedDataPreferenceAccessor.deviceName)

    suspend fun checkRegistration() {
        if (!wrapper.isRegistered)
            register()
    }

    suspend fun getAvailableSubscribers(): List<String> {
        init()
        return wrapper.getSubscribers()
    }

    val enabled
        get() = sharedDataPreferenceAccessor.enabledFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            sharedDataPreferenceAccessor.enabled
        )

    fun setEnabled(value: Boolean) {
        sharedDataPreferenceAccessor.enabled = value
    }

    val deviceName
        get() = sharedDataPreferenceAccessor.deviceNameFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            sharedDataPreferenceAccessor.deviceName
        )

    fun setDeviceName(value: String) {
        sharedDataPreferenceAccessor.deviceName = value
    }

    val subscribers
        get() = sharedDataPreferenceAccessor.subscribersFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            sharedDataPreferenceAccessor.subscribers
        )

    fun setSubscribers(value: List<String>) {
        sharedDataPreferenceAccessor.subscribers = value
    }

    val useWifi
        get() = sharedDataPreferenceAccessor.wifiOnlyFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            sharedDataPreferenceAccessor.wifiOnly
        )

    fun setUseWifi(value: Boolean) {
        sharedDataPreferenceAccessor.wifiOnly = value
    }
}
