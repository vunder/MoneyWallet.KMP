package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.helpers.MapHelper
import ru.alexeystarchikov.moneywallet.preferences.domain.DataExportState
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class ExportToCsvViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    private val _allAccountsFlow = MutableStateFlow(true)
    private val _selectedAccount = MutableStateFlow<AccountWithCurrency?>(null)
    private val _dataExportStateFlow = MutableStateFlow<DataExportState>(DataExportState.None)

    val allAccounts = _allAccountsFlow.asStateFlow()
    fun setAllAccounts(value: Boolean) =
        _allAccountsFlow.update { value }

    val accounts = database.accountRepo.allWithCurrencyAndBalance
        .map { list ->
            val showClosedAccounts = preferenceAccessor.showClosedAccounts
            val preserveDecimals = preferenceAccessor.preserveDecimals
            list
                .filter { showClosedAccounts || it.account.isOpen }
                .onEach { it.currency.setPreserveDecimals(preserveDecimals) }
        }

    val selectedAccount = combine(
        _selectedAccount,
        accounts
    ) { selected, all ->
        selected ?: all.first()
    }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            database.accountDao.firstWithCurrency()!!
        )

    fun setSelectedAccount(value: AccountWithCurrency) =
        _selectedAccount.update { value }

    private var _startDate: LocalDate? = null
    var startDate: LocalDate
        get() = _startDate ?: if (database.transactionDao.noTransactions())
            LocalDate.now()
        else
            database.transactionDao.minDate()?.toInstant()?.atZone(ZoneId.systemDefault())
                ?.toLocalDate() ?: LocalDate.now()
        set(value) {
            _startDate = value
        }

    private var _endDate: LocalDate? = null
    var endDate: LocalDate
        get() = _endDate ?: if (database.transactionDao.noTransactions())
            LocalDate.now()
        else
            database.transactionDao.maxDate()?.toInstant()?.atZone(ZoneId.systemDefault())
                ?.toLocalDate() ?: LocalDate.now()
        set(value) {
            _endDate = value
        }

    var dateFormat: String
        get() = preferenceAccessor.exportDateFormat
        set(value) {
            if (value != preferenceAccessor.exportDateFormat)
                preferenceAccessor.exportDateFormat = value

        }
    var decimalSeparator: String
        get() = preferenceAccessor.exportDecimalSeparator
        set(value) {
            if (value != preferenceAccessor.exportDecimalSeparator)
                preferenceAccessor.exportDecimalSeparator = value
        }
    var groupSeparator: String
        get() = preferenceAccessor.exportGroupSeparator
        set(value) {
            if (value != preferenceAccessor.exportGroupSeparator)
                preferenceAccessor.exportGroupSeparator = value
        }

    var fieldsOrder: List<Pair<ExportField, Boolean>>
        get() {
            val order = preferenceAccessor.exportFieldsOrder
            return if (!order.isNullOrBlank()) {
                val stringMap = MapHelper.unpack(order)
                val list = mutableListOf<Pair<ExportField, Boolean>>()
                for (key in stringMap.keys) {
                    list.add(ExportField.valueOf(key) to java.lang.Boolean.parseBoolean(stringMap[key]))
                }
                for (f in ExportField.entries) {
                    if (!list.any { it.first == f })
                        list.add(f to false)
                }
                list
            } else {
                ExportField.entries.map { it to true }
            }
        }
        set(value) {
            preferenceAccessor.exportFieldsOrder =
                value.joinToString("&") { it.first.toString() + "=" + it.second.toString() }
        }

    val dataExportState = _dataExportStateFlow.asStateFlow()

    suspend fun launchCsvExport() {
        if (_allAccountsFlow.value)
            _dataExportStateFlow.update { DataExportState.ExportingAllAccountToCsv }
        else if (_selectedAccount.value != null)
            _dataExportStateFlow.update {
                DataExportState.ExportingSingleAccountToCsv(
                    _selectedAccount.value!!.account.name
                )
            }
        delay(5000)
        _dataExportStateFlow.update { DataExportState.ExportCompleted }
    }

    fun cancelExport() {
        _dataExportStateFlow.update { DataExportState.None }
    }
}
