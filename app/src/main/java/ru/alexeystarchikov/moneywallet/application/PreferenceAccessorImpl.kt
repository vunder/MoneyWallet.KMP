package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale

class PreferenceAccessorImpl(context: Context) : PreferenceAccessor {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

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
}
