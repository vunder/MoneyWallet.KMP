package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale

class PreferenceAccessorImpl(context: Context) : PreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    // Confirmations
    private val _exitConfirmationFlow = MutableStateFlow(0)
    private val _scheduledTransactionExecutionFlow = MutableStateFlow(0)
    private val _confirmChangesCancellationFlow = MutableStateFlow(0)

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
        }
    }
}
