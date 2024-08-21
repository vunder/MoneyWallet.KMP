package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.reports.useCases.toDateAtEndOfDay
import ru.alexeystarchikov.moneywallet.reports.useCases.toDateWithoutTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataExport.CsvDataExporter
import ru.alexeystarchikov.moneywallet.dataExport.ExcelDataExporter
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.MapHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.database.domain.ExportType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@OptIn(SavedStateHandleSaveableApi::class)
@HiltViewModel
class ExportToDataViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    savedStateHandle: SavedStateHandle,
    private val accountModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _allAccountsFlow = MutableStateFlow(true)
    private val _selectedAccount = MutableStateFlow<AccountUiModel?>(null)
    private val _dataExportStateFlow = MutableStateFlow<DataExportState>(DataExportState.None)

    val allAccounts = _allAccountsFlow.asStateFlow()

    fun setAllAccounts(value: Boolean) =
        _allAccountsFlow.update { value }

    val accounts = combine(
        database.accountRepo.allWithBalance,
        database.currencyRepo.observeAll.map { list -> list.associateBy { it.id } }
    ) { accounts, currencies ->
        val showClosedAccounts = appPreferenceAccessor.showClosedAccounts
        val preserveDecimals = appPreferenceAccessor.preserveDecimals
        accounts
            .filter { showClosedAccounts || it.isOpen }
            .map {
                val currency = currencies[it.currencyId] ?: Currency.UNKNOWN
                currency.setPreserveDecimals(preserveDecimals)
                accountModelFactory.create(it, currency)
            }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val selectedAccount = combine(
        _selectedAccount,
        accounts.filter { it.isNotEmpty() }
    ) { selected, all ->
        selected ?: all.first()
    }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AccountUiModel.EMPTY
        )

    fun setSelectedAccount(value: AccountUiModel) =
        _selectedAccount.update { value }

    var startDate: LocalDate by savedStateHandle.saveable {
        val initial = if (database.transactionDao.noTransactions())
            LocalDate.now()
        else
            database.transactionDao.minDate()?.toInstant()?.atZone(ZoneId.systemDefault())
                ?.toLocalDate() ?: LocalDate.now()
        mutableStateOf(initial)
    }

    var endDate: LocalDate by savedStateHandle.saveable {
        val initial = if (database.transactionDao.noTransactions())
            LocalDate.now()
        else
            database.transactionDao.maxDate()?.toInstant()?.atZone(ZoneId.systemDefault())
                ?.toLocalDate() ?: LocalDate.now()
        mutableStateOf(initial)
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

    fun launchCsvExport(context: Context) {
        val job = Job()
        val allAccounts = _allAccountsFlow.value
        val account = _selectedAccount.value ?: AccountUiModel.EMPTY

        if (allAccounts)
            _dataExportStateFlow.update {
                DataExportState.ExportingAllAccounts(job, ExportType.CsvExport)
            }
        else
            _dataExportStateFlow.update {
                DataExportState.ExportingSingleAccount(job, ExportType.CsvExport, account.name)
            }
        CoroutineScope(Dispatchers.IO + job).launch {
            val exportFolder = File(context.filesDir.path + "/exports")
            if (!exportFolder.exists()) {
                if (!exportFolder.mkdir()) {
                    job.complete()
                    _dataExportStateFlow.update { DataExportState.None }
                    return@launch
                }
            } else {
                val files = exportFolder.listFiles()
                if (files != null) {
                    for (file in files) {
                        if (!file.delete()) {
                            Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                        }
                    }
                }
            }

            val filename = (
                    if (allAccounts)
                        "MoneyWallet "
                                + SimpleDateFormat(
                            "dd-MM-yyyy HH-mm-ss", Locale.getDefault()
                        ).format(Calendar.getInstance(Locale.getDefault()).time)
                    else
                        account.name
                    ) + ".csv"

            try {
                val map = LinkedHashMap<ExportField, Boolean>()
                fieldsOrder.forEach { map[it.first] = it.second }
                val exporter = CsvDataExporter(
                    map,
                    preferenceAccessor.exportDateFormat,
                    preferenceAccessor.exportDecimalSeparator,
                    preferenceAccessor.exportGroupSeparator,
                    database
                )
                FileOutputStream(File(exportFolder, filename)).use { outputStream ->
                    if (allAccounts)
                        exporter.exportAllAccounts(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay(),
                            outputStream,
                            job
                        )
                    else
                        exporter.exportSingleAccount(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay(),
                            account.id,
                            outputStream,
                            job
                        )
                }

                if (job.isActive) {
                    _dataExportStateFlow.update {
                        DataExportState.ExportCompleted(
                            File(exportFolder, filename),
                            ExportType.CsvExport
                        )
                    }
                } else {
                    File(exportFolder, filename).delete()
                    _dataExportStateFlow.update { DataExportState.None }
                }
            } catch (e: CancellationException) {
                File(exportFolder, filename).delete()
                _dataExportStateFlow.update { DataExportState.None }
            } catch (e: Exception) {
                job.cancel()
                File(exportFolder, filename).delete()
                val properties = mutableMapOf<String, String>(
                    "Source" to "CsvExport",
                    "AllAccounts" to java.lang.Boolean.toString(allAccounts),
                    "startDate" to startDate.toString(),
                    "endDate" to endDate.toString(),
                    "Filename" to filename,
                    "ExportDateFormat" to preferenceAccessor.exportDateFormat,
                    "ExportDecimalSeparator" to preferenceAccessor.exportDecimalSeparator,
                    "ExportGroupSeparator" to preferenceAccessor.exportGroupSeparator
                )
                CrashesHelper.logError(e, properties)

                _dataExportStateFlow.update {
                    DataExportState.ExportError(
                        e.message ?: e.javaClass.name,
                        ExportType.CsvExport
                    )
                }
            }
        }
    }

    fun launchExcelExport(context: Context) {
        val job = Job()
        val allAccounts = _allAccountsFlow.value
        val account = _selectedAccount.value ?: AccountUiModel.EMPTY

        if (allAccounts)
            _dataExportStateFlow.update {
                DataExportState.ExportingAllAccounts(job, ExportType.ExcelExport)
            }
        else
            _dataExportStateFlow.update {
                DataExportState.ExportingSingleAccount(job, ExportType.ExcelExport, account.name)
            }
        CoroutineScope(Dispatchers.IO + job).launch {
            val exportFolder = File(context.filesDir.path + "/exports")
            if (!exportFolder.exists()) {
                if (!exportFolder.mkdir()) {
                    job.complete()
                    _dataExportStateFlow.update { DataExportState.None }
                    return@launch
                }
            } else {
                val files = exportFolder.listFiles()
                if (files != null) {
                    for (file in files) {
                        if (!file.delete()) {
                            Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                        }
                    }
                }
            }

            val filename = (
                    if (allAccounts)
                        "MoneyWallet "
                                + SimpleDateFormat(
                            "dd-MM-yyyy HH-mm-ss", Locale.getDefault()
                        ).format(Calendar.getInstance(Locale.getDefault()).time)
                    else
                        account.name
                    ) + ".xls"

            try {
                val map = LinkedHashMap<ExportField, Boolean>()
                fieldsOrder.forEach { map[it.first] = it.second }
                val exporter = ExcelDataExporter(
                    map,
                    database
                )
                FileOutputStream(File(exportFolder, filename)).use { outputStream ->
                    if (allAccounts)
                        exporter.exportAllAccounts(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay(),
                            outputStream,
                            job
                        )
                    else
                        exporter.exportSingleAccount(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay(),
                            account.id,
                            outputStream,
                            job
                        )
                }

                if (job.isActive) {
                    _dataExportStateFlow.update {
                        DataExportState.ExportCompleted(
                            File(exportFolder, filename),
                            ExportType.ExcelExport
                        )
                    }
                } else {
                    File(exportFolder, filename).delete()
                    _dataExportStateFlow.update { DataExportState.None }
                }
            } catch (e: CancellationException) {
                File(exportFolder, filename).delete()
                _dataExportStateFlow.update { DataExportState.None }
            } catch (e: Exception) {
                job.cancel()
                File(exportFolder, filename).delete()
                val properties = mutableMapOf<String, String>(
                    "Source" to "ExcelExport",
                    "AllAccounts" to java.lang.Boolean.toString(allAccounts),
                    "startDate" to startDate.toString(),
                    "endDate" to endDate.toString(),
                    "Filename" to filename
                )
                CrashesHelper.logError(e, properties)

                _dataExportStateFlow.update {
                    DataExportState.ExportError(
                        e.message ?: e.javaClass.name,
                        ExportType.ExcelExport
                    )
                }
            }
        }
    }

    fun finishExport() = _dataExportStateFlow.update { DataExportState.None }
}
