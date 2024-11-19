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
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PreferenceAccessorImpl(
    context: Context,
    private val appTracerConfigurator: AppTracerConfigurator
) : PreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    // Confirmations
    private val _exitConfirmationFlow = MutableStateFlow(0)
    private val _scheduledTransactionExecutionFlow = MutableStateFlow(0)
    private val _confirmChangesCancellationFlow = MutableStateFlow(0)

    // Analytics
    private val _crashReportsFlow = MutableStateFlow(0)
    private val _autoSendCrashReportsFlow = MutableStateFlow(0)
    private val _sendAnalyticsFlow = MutableStateFlow(0)

    private val _proVersionStatusFlow = MutableStateFlow(0)

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override var exitConfirmation: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.APP_EXIT_CONFIRMATION, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.APP_EXIT_CONFIRMATION, value)
            }
        }
    override val exitConfirmationFlow: Flow<Boolean>
        get() = _exitConfirmationFlow.map { exitConfirmation }

    override var scheduledTransactionExecution: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, value)
            }
        }
    override val scheduledTransactionExecutionFlow: Flow<Boolean>
        get() = _scheduledTransactionExecutionFlow.map { scheduledTransactionExecution }

    override var confirmChangesCancellation: Boolean
        get() = _preferences.getBoolean(
            PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION,
            true
        )
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION, value)
            }
        }
    override val confirmChangesCancellationFlow: Flow<Boolean>
        get() = _confirmChangesCancellationFlow.map { confirmChangesCancellation }

    override var crashReports: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.CRASH_REPORTS_ENABLED, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.CRASH_REPORTS_ENABLED, value)
            }
            appTracerConfigurator.setCrashReportEnabled(value)
        }
    override val crashReportsFlow: Flow<Boolean>
        get() = _crashReportsFlow.map { crashReports }

    override var autoSendCrashReports: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.CRASH_REPORTS_AUTO_SEND, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.CRASH_REPORTS_AUTO_SEND, value)
            }
            appTracerConfigurator.autoSendCrashReports(value)
        }
    override val autoSendCrashReportsFlow: Flow<Boolean>
        get() = _autoSendCrashReportsFlow.map { autoSendCrashReports }

    override var sendAnalytics: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ANALYTICS_ENABLED, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ANALYTICS_ENABLED, value)
            }
            appTracerConfigurator.setAnalyticsEnabled(value)
        }
    override val sendAnalyticsFlow: Flow<Boolean>
        get() = _sendAnalyticsFlow.map { sendAnalytics }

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

    override fun fulfillProVersion(fulfilled: Boolean) {
        _preferences.edit {
            putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, fulfilled)
            if (fulfilled)
                putLong(PreferencesHelper.PRO_VERSION_LAST_CHECK, Date().time)
            else
                remove(PreferencesHelper.PRO_VERSION_LAST_CHECK)
        }
    }

    override var exportDateFormat: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_DATE_FORMAT,
            SimpleDateFormat.getDateInstance().toString()
        ) ?: SimpleDateFormat.getDateInstance().toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_DATE_FORMAT, value)
            }
        }

    override var exportDecimalSeparator: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_DECIMAL_SEPARATOR,
            DecimalFormatSymbols.getInstance().decimalSeparator.toString()
        ) ?: DecimalFormatSymbols.getInstance().decimalSeparator.toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_DECIMAL_SEPARATOR, value)
            }
        }

    override var exportGroupSeparator: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_GROUP_SEPARATOR,
            DecimalFormatSymbols.getInstance().groupingSeparator.toString()
        ) ?: DecimalFormatSymbols.getInstance().groupingSeparator.toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_GROUP_SEPARATOR, value)
            }
        }

    override var exportFieldsOrder: String?
        get() = _preferences.getString(PreferencesHelper.EXPORT_FIELDS_ORDER, null)
        set(value) {
            _preferences.edit {
                if (!value.isNullOrBlank())
                    putString(PreferencesHelper.EXPORT_FIELDS_ORDER, value)
                else
                    remove(PreferencesHelper.EXPORT_FIELDS_ORDER)
            }
        }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.APP_EXIT_CONFIRMATION -> _exitConfirmationFlow.update { it + 1 }
            PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION -> _scheduledTransactionExecutionFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION -> _confirmChangesCancellationFlow.update { it + 1 }
            PreferencesHelper.CRASH_REPORTS_ENABLED -> _crashReportsFlow.update { it + 1 }
            PreferencesHelper.CRASH_REPORTS_AUTO_SEND -> _autoSendCrashReportsFlow.update { it + 1 }
            PreferencesHelper.ANALYTICS_ENABLED -> _sendAnalyticsFlow.update { it + 1 }
            PreferencesHelper.PRO_VERSION_AVAILABILITY, PreferencesHelper.PRO_VERSION_LAST_CHECK -> _proVersionStatusFlow.update { it + 1 }
        }
    }
}
