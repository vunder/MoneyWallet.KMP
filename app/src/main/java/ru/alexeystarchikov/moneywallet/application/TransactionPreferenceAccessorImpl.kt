package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.encrypt
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.Locale

class TransactionPreferenceAccessorImpl(context: Context) : TransactionPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val _fieldsOrderPreferences = context.getSharedPreferences(
        PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER,
        Context.MODE_PRIVATE
    )

    private val _preserveDecimalsFlow = MutableStateFlow(0)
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

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override var preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.PRESERVE_DECIMALS, value)
            }
        }
    override val preserveDecimalsFlow: Flow<Boolean>
        get() = _preserveDecimalsFlow.map { preserveDecimals }

    override var showTime: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, value)
            }
        }
    override val showTimeFlow: Flow<Boolean>
        get() = _showTimeFlow.map { showTime }

    override var dateFormat: String
        get() = _preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")
            ?: "dd/MM"
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.TRANSACTION_DATE_FORMAT, value)
            }
        }
    override val dateFormatFlow: Flow<String>
        get() = _dateFormatFlow.map { dateFormat }

    override val timeFormat: String
        get() = "HH:mm"

    override var transactionAutoFill: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, value)
            }
        }
    override val transactionAutoFillFlow: Flow<Boolean>
        get() = _transactionAutoFillFlow.map { transactionAutoFill }

    override var autoFillingFields: String?
        get() = _preferences.getString(PreferencesHelper.AUTO_FILLING_FIELDS, null)
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.AUTO_FILLING_FIELDS, value)
            }
        }
    override val autoFillingFieldsFlow: Flow<String?>
        get() = _autoFillingFieldsFlow.map { autoFillingFields }

    override var autoCorrectAmount: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, value)
            }
        }
    override val autoCorrectAmountFlow: Flow<Boolean>
        get() = _autoCorrectAmountFlow.map { autoCorrectAmount }

    override var useLocationByDefault: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, value)
            }
        }
    override val useLocationByDefaultFlow: Flow<Boolean>
        get() = _useLocationByDefaultFlow.map { useLocationByDefault }

    override var activateReceiverSearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, value)
            }
        }
    override val activateReceiverSearchFlow: Flow<Boolean>
        get() = _activateReceiverSearchFlow.map { activateReceiverSearch }

    override var activateCategorySearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, value)
            }
        }
    override val activateCategorySearchFlow: Flow<Boolean>
        get() = _activateCategorySearchFlow.map { activateCategorySearch }

    override var activateProjectSearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, value)
            }
        }
    override val activateProjectSearchFlow: Flow<Boolean>
        get() = _activateProjectSearchFlow.map { activateProjectSearch }

    override var useContacts: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.USE_CONTACTS, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.USE_CONTACTS, value)
            }
        }
    override val useContactsFlow: Flow<Boolean>
        get() = _useContactsFlow.map { useContacts }

    override var generateTransactionNumber: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, value)
            }
        }
    override val generateTransactionNumberFlow: Flow<Boolean>
        get() = _generateTransactionNumberFlow.map { generateTransactionNumber }

    override var transactionTemplateFields: TransactionTemplateFields
        get() = TransactionTemplateFields(
            _preferences.getInt(
                PreferencesHelper.TRANSACTION_TEMPLATE_FIELDS,
                TransactionTemplateFields.all.value
            )
        )
        set(value) {
            _preferences.edit {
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
        get() = _preferences.getBoolean(PreferencesHelper.GROUP_TRANSACTIONS, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.GROUP_TRANSACTIONS, value)
            }
        }
    override val groupTransactionsFlow: Flow<Boolean>
        get() = _groupTransactions.map { groupTransactions }

    override var fillSplitsFromReceipt: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, value)
            }
        }
    override val fillSplitsFromReceiptFlow: Flow<Boolean>
        get() = _fillSplitsFromReceiptFlow.map { fillSplitsFromReceipt }

    override var fnsLogin: String?
        get() = _preferences.getString(PreferencesHelper.FNS_LK_LOGIN, null)?.decrypt()
        set(value) {
            _preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_LOGIN, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_LOGIN) }
            }
        }
    override val fnsLoginFlow: Flow<String?>
        get() = _fnsLoginFlow.map { fnsLogin }

    override var fnsPassword: String?
        get() = _preferences.getString(PreferencesHelper.FNS_LK_PASSWORD, null)?.decrypt()
        set(value) {
            _preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_PASSWORD, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_PASSWORD) }
            }
        }
    override val fnsPasswordFlow: Flow<String?>
        get() = _fnsPasswordFlow.map { fnsPassword }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
        _fieldsOrderPreferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == _fieldsOrderPreferences)
            _fieldsOrder.update { it + 1 }
        else {
            if (sharedPreferences == null || key == null)
                return

            when (key) {
                PreferencesHelper.PRESERVE_DECIMALS -> _preserveDecimalsFlow.update { it + 1 }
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
}
