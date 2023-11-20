package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import java.util.UUID

class PreferenceAccessorImpl(context: Context) : PreferenceAccessor {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    override val preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
    override val lastUsedAccountId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID)
    override val transactionDateFormat: String
        get() = _preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")!!.replace("/", ".")
    override val showTransactionTime: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    override val transactionTimeFormat: String
        get() = "HH:mm"
    override val autogenerateTransactionNumber: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)

}
