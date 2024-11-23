package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.encrypt
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Option
import java.util.Locale

class TransactionPreferenceAccessorImpl(context: Context) : TransactionPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    PRESERVE_DECIMALS.name,
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(TRANSACTION_PREFS_NAME) }
    )

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val _fieldsOrderPreferences = context.getSharedPreferences(
        PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER,
        Context.MODE_PRIVATE
    )

    private val _showTimeFlow = MutableStateFlow(0)
    private val _dateFormatFlow = MutableStateFlow(0)
    private val _transactionAutoFillFlow = MutableStateFlow(0)
    private val _autoFillingFieldsFlow = MutableStateFlow(0)
    private val _autoCorrectAmountFlow = MutableStateFlow(0)
    private val _useLocationByDefaultFlow = MutableStateFlow(0)
    private val _activateCategorySearchFlow = MutableStateFlow(0)
    private val _activateReceiverSearchFlow = MutableStateFlow(0)
    private val _activateProjectSearchFlow = MutableStateFlow(0)
    private val _useContactsFlow = MutableStateFlow(0)
    private val _generateTransactionNumberFlow = MutableStateFlow(0)
    private val _transactionTemplateFields = MutableStateFlow(0)
    private val _groupTransactions = MutableStateFlow(0)

    // Transaction fields order
    private val _fieldsOrder = MutableStateFlow(0)
    private val allFields = listOf(
        "DatePicker",
        "AmountTextBox",
        "CategorySelect",
        "ReceiverSelect",
        "AccountSelect",
        "ConfirmationAndLocation",
        "MemoEdit",
        "ProjectSelect",
        "NumberEdit",
        "ContactEdit",
        "TagsEdit"
    )

    // QR
    private val _fillSplitsFromReceiptFlow = MutableStateFlow(0)
    private val _fnsLoginFlow = MutableStateFlow(0)
    private val _fnsPasswordFlow = MutableStateFlow(0)

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[PRESERVE_DECIMALS]?.let {
                Option("application.preservedecimals", java.lang.Boolean.toString(it))
            },
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.preservedecimals" && !it.value.isNullOrBlank() }
                ?.let { data[PRESERVE_DECIMALS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(PRESERVE_DECIMALS) }
        }
    }

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override suspend fun setPreserveDecimals(value: Boolean) {
        _preferences.edit { it[PRESERVE_DECIMALS] = value }
    }

    override val preserveDecimalsFlow = _preferences.data
        .map { it[PRESERVE_DECIMALS] ?: false }

    override var showTime: Boolean
        get() = preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, value)
            }
        }
    override val showTimeFlow: Flow<Boolean>
        get() = _showTimeFlow.map { showTime }

    override var dateFormat: String
        get() = preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")
            ?: "dd/MM"
        set(value) {
            preferences.edit {
                putString(PreferencesHelper.TRANSACTION_DATE_FORMAT, value)
            }
        }
    override val dateFormatFlow: Flow<String>
        get() = _dateFormatFlow.map { dateFormat }

    override val timeFormat: String
        get() = "HH:mm"

    override var transactionAutoFill: Boolean
        get() = preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, value)
            }
        }
    override val transactionAutoFillFlow: Flow<Boolean>
        get() = _transactionAutoFillFlow.map { transactionAutoFill }

    override var autoFillingFields: String?
        get() = preferences.getString(PreferencesHelper.AUTO_FILLING_FIELDS, null)
        set(value) {
            preferences.edit {
                putString(PreferencesHelper.AUTO_FILLING_FIELDS, value)
            }
        }
    override val autoFillingFieldsFlow: Flow<String?>
        get() = _autoFillingFieldsFlow.map { autoFillingFields }

    override var autoCorrectAmount: Boolean
        get() = preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, value)
            }
        }
    override val autoCorrectAmountFlow: Flow<Boolean>
        get() = _autoCorrectAmountFlow.map { autoCorrectAmount }

    override var useLocationByDefault: Boolean
        get() = preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, value)
            }
        }
    override val useLocationByDefaultFlow: Flow<Boolean>
        get() = _useLocationByDefaultFlow.map { useLocationByDefault }

    override var activateReceiverSearch: Boolean
        get() = preferences.getBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, value)
            }
        }
    override val activateReceiverSearchFlow: Flow<Boolean>
        get() = _activateReceiverSearchFlow.map { activateReceiverSearch }

    override var activateCategorySearch: Boolean
        get() = preferences.getBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, value)
            }
        }
    override val activateCategorySearchFlow: Flow<Boolean>
        get() = _activateCategorySearchFlow.map { activateCategorySearch }

    override var activateProjectSearch: Boolean
        get() = preferences.getBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, value)
            }
        }
    override val activateProjectSearchFlow: Flow<Boolean>
        get() = _activateProjectSearchFlow.map { activateProjectSearch }

    override var useContacts: Boolean
        get() = preferences.getBoolean(PreferencesHelper.USE_CONTACTS, true)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.USE_CONTACTS, value)
            }
        }
    override val useContactsFlow: Flow<Boolean>
        get() = _useContactsFlow.map { useContacts }

    override var generateTransactionNumber: Boolean
        get() = preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, value)
            }
        }
    override val generateTransactionNumberFlow: Flow<Boolean>
        get() = _generateTransactionNumberFlow.map { generateTransactionNumber }

    override var transactionTemplateFields: TransactionTemplateFields
        get() = TransactionTemplateFields(
            preferences.getInt(
                PreferencesHelper.TRANSACTION_TEMPLATE_FIELDS,
                TransactionTemplateFields.all.value
            )
        )
        set(value) {
            preferences.edit {
                if (value == TransactionTemplateFields.all)
                    remove(PreferencesHelper.TRANSACTION_TEMPLATE_FIELDS)
                else
                    putInt(PreferencesHelper.TRANSACTION_TEMPLATE_FIELDS, value.value)
            }
        }
    override val transactionTemplateFieldsFlow: Flow<TransactionTemplateFields>
        get() = _transactionTemplateFields.map { transactionTemplateFields }

    override var fieldsOrder: List<String>
        get() {
            val newList = allFields.toMutableList()
            allFields.forEach {
                val position = _fieldsOrderPreferences.getInt(it, -1)
                if (position > -1) {
                    newList.add(position, newList.removeAt(newList.indexOf(it)))
                }
            }
            return newList.toList()
        }
        set(value) {
            _fieldsOrderPreferences.edit {
                value.forEachIndexed { index, s ->
                    putInt(s, index)
                }
            }
        }
    override val fieldsOrderFlow: Flow<List<String>>
        get() = _fieldsOrder.map { fieldsOrder }

    override var groupTransactions: Boolean
        get() = preferences.getBoolean(PreferencesHelper.GROUP_TRANSACTIONS, false)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.GROUP_TRANSACTIONS, value)
            }
        }
    override val groupTransactionsFlow: Flow<Boolean>
        get() = _groupTransactions.map { groupTransactions }

    override var fillSplitsFromReceipt: Boolean
        get() = preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false)
        set(value) {
            preferences.edit {
                putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, value)
            }
        }
    override val fillSplitsFromReceiptFlow: Flow<Boolean>
        get() = _fillSplitsFromReceiptFlow.map { fillSplitsFromReceipt }

    override var fnsLogin: String?
        get() = preferences.getString(PreferencesHelper.FNS_LK_LOGIN, null)?.decrypt()
        set(value) {
            preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_LOGIN, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_LOGIN) }
            }
        }
    override val fnsLoginFlow: Flow<String?>
        get() = _fnsLoginFlow.map { fnsLogin }

    override var fnsPassword: String?
        get() = preferences.getString(PreferencesHelper.FNS_LK_PASSWORD, null)?.decrypt()
        set(value) {
            preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_PASSWORD, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_PASSWORD) }
            }
        }
    override val fnsPasswordFlow: Flow<String?>
        get() = _fnsPasswordFlow.map { fnsPassword }

    init {
        preferences.registerOnSharedPreferenceChangeListener(this)
        _fieldsOrderPreferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == _fieldsOrderPreferences)
            _fieldsOrder.update { it + 1 }
        else {
            if (sharedPreferences == null || key == null)
                return

            when (key) {
                PreferencesHelper.SHOW_TRANSACTION_TIME -> _showTimeFlow.update { it + 1 }
                PreferencesHelper.TRANSACTION_DATE_FORMAT -> _dateFormatFlow.update { it + 1 }
                PreferencesHelper.TRANSACTION_AUTO_FILL -> _transactionAutoFillFlow.update { it + 1 }
                PreferencesHelper.AUTO_FILLING_FIELDS -> _autoFillingFieldsFlow.update { it + 1 }
                PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT -> _autoCorrectAmountFlow.update { it + 1 }
                PreferencesHelper.USE_LOCATION_BY_DEFAULT -> _useLocationByDefaultFlow.update { it + 1 }
                PreferencesHelper.ACTIVATE_RECEIVER_SEARCH -> _activateReceiverSearchFlow.update { it + 1 }
                PreferencesHelper.ACTIVATE_CATEGORY_SEARCH -> _activateCategorySearchFlow.update { it + 1 }
                PreferencesHelper.ACTIVATE_PROJECT_SEARCH -> _activateProjectSearchFlow.update { it + 1 }
                PreferencesHelper.USE_CONTACTS -> _useContactsFlow.update { it + 1 }
                PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER -> _generateTransactionNumberFlow.update { it + 1 }
                PreferencesHelper.FILL_SPLIT_FROM_RECEIPT -> _fillSplitsFromReceiptFlow.update { it + 1 }
                PreferencesHelper.FNS_LK_LOGIN -> _fnsLoginFlow.update { it + 1 }
                PreferencesHelper.FNS_LK_PASSWORD -> _fnsPasswordFlow.update { it + 1 }
                PreferencesHelper.TRANSACTION_TEMPLATE_FIELDS -> _transactionTemplateFields.update { it + 1 }
                PreferencesHelper.GROUP_TRANSACTIONS -> _groupTransactions.update { it + 1 }
            }
        }
    }

    private companion object {
        val PRESERVE_DECIMALS = booleanPreferencesKey("preserve_decimals")

        const val TRANSACTION_PREFS_NAME = "TransactionPreferences"
    }
}
