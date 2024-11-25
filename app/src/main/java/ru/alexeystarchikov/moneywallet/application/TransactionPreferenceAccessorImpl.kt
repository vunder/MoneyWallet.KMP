package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
                    SHOW_TRANSACTION_TIME.name,
                    TRANSACTION_DATE_FORMAT.name,
                    TRANSACTION_AUTO_FILL.name,
                    AUTO_FILLING_FIELDS.name,
                    TRANSACTION_AUTO_CORRECT_AMOUNT.name,
                    USE_LOCATION_BY_DEFAULT.name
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
            data[SHOW_TRANSACTION_TIME]?.let {
                Option("application.showtransactiontime", java.lang.Boolean.toString(it))
            },
            data[TRANSACTION_DATE_FORMAT]?.let {
                Option("application.transactiondateformat", it)
            },
            data[TRANSACTION_AUTO_FILL]?.let {
                Option("application.transactionautofill", java.lang.Boolean.toString(it))
            },
            data[AUTO_FILLING_FIELDS]?.let {
                Option(
                    "application.autofillingfields",
                    it.split(",").joinToString("&") { x -> "$x=True" })
            },
            data[TRANSACTION_AUTO_CORRECT_AMOUNT]?.let {
                Option("application.TRANSACTION_AUTO_CORRECT_AMOUNT", java.lang.Boolean.toString(it))
            },
            data[USE_LOCATION_BY_DEFAULT]?.let {
                Option("application.defaultlocationusage", java.lang.Boolean.toString(it))
            },
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.preservedecimals" && !it.value.isNullOrBlank() }
                ?.let { data[PRESERVE_DECIMALS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(PRESERVE_DECIMALS) }
            options.firstOrNull { it.name == "application.showtransactiontime" && !it.value.isNullOrBlank() }
                ?.let { data[SHOW_TRANSACTION_TIME] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(SHOW_TRANSACTION_TIME) }
            options.firstOrNull { it.name == "application.transactiondateformat" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_DATE_FORMAT] = it.value!! }
                ?: run { data.remove(TRANSACTION_DATE_FORMAT) }
            options.firstOrNull { it.name == "application.transactionautofill" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_AUTO_FILL] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(TRANSACTION_AUTO_FILL) }
            options.firstOrNull { it.name == "application.autofillingfields" && !it.value.isNullOrBlank() }
                ?.let { o ->
                    data[AUTO_FILLING_FIELDS] = o.value!!
                        .split("&".toRegex())
                        .map { it.split("=".toRegex()) }
                        .filter { it.size > 1 && it.last() == "True" }
                        .joinToString(",") { it.first() }
                }
                ?: run { data.remove(AUTO_FILLING_FIELDS) }
            options.firstOrNull { it.name == "application.TRANSACTION_AUTO_CORRECT_AMOUNT" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_AUTO_CORRECT_AMOUNT] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(TRANSACTION_AUTO_CORRECT_AMOUNT) }
            options.firstOrNull { it.name == "application.defaultlocationusage" && !it.value.isNullOrBlank() }
                ?.let { data[USE_LOCATION_BY_DEFAULT] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.remove(USE_LOCATION_BY_DEFAULT) }
        }
    }

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override suspend fun setPreserveDecimals(value: Boolean) {
        _preferences.edit { it[PRESERVE_DECIMALS] = value }
    }

    override val preserveDecimalsFlow = _preferences.data
        .map { it[PRESERVE_DECIMALS] ?: false }

    override suspend fun setShowTime(value: Boolean) {
        _preferences.edit { it[SHOW_TRANSACTION_TIME] = value }
    }

    override val showTimeFlow: Flow<Boolean> = _preferences.data
        .map { it[SHOW_TRANSACTION_TIME] ?: false }

    override suspend fun setDateFormat(value: String) {
        _preferences.edit { it[TRANSACTION_DATE_FORMAT] = value }
    }

    override val dateFormatFlow: Flow<String> = _preferences.data
        .map { it[TRANSACTION_DATE_FORMAT] ?: "dd/MM" }
        .map { it.replace('/', '.') }

    override val timeFormat: String = "HH:mm"

    override suspend fun setTransactionAutoFill(value: Boolean) {
        _preferences.edit { it[TRANSACTION_AUTO_FILL] = value }
    }

    override val transactionAutoFillFlow: Flow<Boolean> = _preferences.data
        .map { it[TRANSACTION_AUTO_FILL] ?: true }

    override suspend fun setAutoFillingFields(value: String?) {
        _preferences.edit {
            if (!value.isNullOrBlank())
                it[AUTO_FILLING_FIELDS] = value
            else
                it.remove(AUTO_FILLING_FIELDS)
        }
    }

    override val autoFillingFieldsFlow: Flow<String?> = _preferences.data
        .map { it[AUTO_FILLING_FIELDS] }

    override suspend fun setAutoCorrectAmount(value: Boolean) {
        _preferences.edit { it[TRANSACTION_AUTO_CORRECT_AMOUNT] = value }
    }

    override val autoCorrectAmountFlow: Flow<Boolean> = _preferences.data
        .map { it[TRANSACTION_AUTO_CORRECT_AMOUNT] ?: true }

    override suspend fun setUseLocationByDefault(value: Boolean) {
        _preferences.edit { it[USE_LOCATION_BY_DEFAULT] = value }
    }

    override val useLocationByDefaultFlow: Flow<Boolean> = _preferences.data
        .map { it[USE_LOCATION_BY_DEFAULT] ?: true }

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
        val SHOW_TRANSACTION_TIME = booleanPreferencesKey("show_transaction_time")
        val TRANSACTION_DATE_FORMAT = stringPreferencesKey("transaction_date_format")
        val TRANSACTION_AUTO_FILL = booleanPreferencesKey("transaction_auto_fill")
        val AUTO_FILLING_FIELDS = stringPreferencesKey("auto_filling_fields")
        val TRANSACTION_AUTO_CORRECT_AMOUNT = booleanPreferencesKey("auto_correct_amount")
        val USE_LOCATION_BY_DEFAULT = booleanPreferencesKey("default_location_usage")

        const val TRANSACTION_PREFS_NAME = "TransactionPreferences"
    }
}
