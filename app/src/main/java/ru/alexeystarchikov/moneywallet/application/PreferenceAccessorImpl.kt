package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import java.util.UUID

class PreferenceAccessorImpl(context: Context) : PreferenceAccessor {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    override val preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
    override val lastUsedAccountId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID)
    override val transactionDateFormat: String
        get() = _preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")!!
            .replace("/", ".")
    override val showTransactionTime: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    override val transactionTimeFormat: String
        get() = "HH:mm"
    override val autogenerateTransactionNumber: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)

    override var accountsOrder: List<UUID>
        get() {
            val valueString = _preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "") ?: ""
            return valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(
                        PreferencesHelper.ACCOUNTS_ORDER,
                        value.joinToString(",") { it.asString() })
                else
                    remove(PreferencesHelper.ACCOUNTS_ORDER)
            }
        }

    override var budgetsOrder: List<UUID>
        get() {
            val valueString = _preferences.getString(PreferencesHelper.BUDGETS_ORDER, "") ?: ""
            return valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(
                        PreferencesHelper.BUDGETS_ORDER,
                        value.joinToString(",") { it.asString() })
                else
                    remove(PreferencesHelper.BUDGETS_ORDER)
            }
        }
}
