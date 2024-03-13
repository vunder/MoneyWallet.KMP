package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.Calendar
import java.util.Locale
import java.util.regex.Pattern

class SharedDataPreferenceAccessorImpl(
    context: Context
) : SharedDataPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _proVersionStatusFlow = MutableStateFlow(0)

    // Shared data
    private val _sharedDataEnabledFlow = MutableStateFlow(0)
    private val _sharedDataDeviceNameFlow = MutableStateFlow(0)
    private val _sharedDataSubscribersFlow = MutableStateFlow(0)

    override val proVersionStatus: PurchaseStatus
        get() {
            if (BuildConfig.DEBUG) return PurchaseStatus.Purchased

            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.DATE, -7)
            val weekAgo = calendar.time.time

            //No check timestamp or last time checked is more than a week ago
            if (!_preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY) ||
                !_preferences.contains(PreferencesHelper.PRO_VERSION_LAST_CHECK)
                || ((_preferences.getLong(
                    PreferencesHelper.PRO_VERSION_LAST_CHECK,
                    0
                ) - weekAgo) < 0)
            ) return PurchaseStatus.Unknown

            return if (_preferences.getBoolean(
                    PreferencesHelper.PRO_VERSION_AVAILABILITY,
                    false
                )
            ) PurchaseStatus.Purchased else PurchaseStatus.NotPurchased
        }
    override val proVersionStatusFlow: Flow<PurchaseStatus>
        get() = _proVersionStatusFlow.map { proVersionStatus }

    override val isProVersion: Boolean
        get() = proVersionStatus == PurchaseStatus.Purchased
    override val isProVersionFlow: Flow<Boolean>
        get() = _proVersionStatusFlow.map { proVersionStatus == PurchaseStatus.Purchased }

    override var sharedDataEnabled: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, value)
            }
        }
    override val sharedDataEnabledFlow: Flow<Boolean>
        get() = _sharedDataEnabledFlow.map { sharedDataEnabled }

    override var sharedDataDeviceName: String?
        get() = _preferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, null)
        set(value) {
            _preferences.edit {
                if (value.isNullOrEmpty())
                    remove(PreferencesHelper.SHARED_DATA_DEVICE_NAME)
                else
                    putString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, value)
            }
        }
    override val sharedDataDeviceNameFlow: Flow<String?>
        get() = _sharedDataDeviceNameFlow.map { sharedDataDeviceName }

    override var sharedDataSubscribers: List<String>
        get() = _preferences.getString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, null)?.split(
            Pattern.quote(",").toRegex()
        ) ?: emptyList()
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, value.joinToString(","))
                else
                    remove(PreferencesHelper.SHARED_DATA_SUBSCRIBERS)
            }
        }
    override val sharedDataSubscribersFlow: Flow<List<String>>
        get() = _sharedDataSubscribersFlow.map { sharedDataSubscribers }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.PRO_VERSION_AVAILABILITY, PreferencesHelper.PRO_VERSION_LAST_CHECK -> _proVersionStatusFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_ENABLED -> _sharedDataEnabledFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_DEVICE_NAME -> _sharedDataDeviceNameFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_SUBSCRIBERS -> _sharedDataSubscribersFlow.update { it + 1 }
        }
    }
}
