package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataExport.CsvDataExporter
import ru.alexeystarchikov.moneywallet.dataExport.ExcelDataExporter
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.MapHelper
import ru.alexeystarchikov.moneywallet.helpers.atEndOfDay
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.database.domain.ExportType
import ru.alexeystarchikov.moneywallet.presentation.LocalDateSaver
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi

@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class,
    ExperimentalUuidApi::class
)
class ExportToDataViewModel(
    private val database: MoneyWalletDatabase,
    private val exportPreferenceAccessor: DataExportPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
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
        transactionPreferenceAccessor.preserveDecimalsFlow
            .flatMapLatest { preserveDecimals ->
                database.currencyRepo.observeAll
                    .map { list ->
                        list
                            .onEach { it.setPreserveDecimals(preserveDecimals) }
                            .associateBy { it.id }
                    }
            },
        appPreferenceAccessor.showClosedAccountsFlow
    ) { accounts, currencies, showClosedAccounts ->
        accounts
            .filter { showClosedAccounts || it.isOpen }
            .map {
                val currency = currencies[it.currencyId] ?: Currency.UNKNOWN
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

    var startDate: LocalDate by savedStateHandle.saveable(stateSaver = LocalDateSaver) {
        val initial = if (database.transactionDao.noTransactions())
            currentLocalDateTime().date
        else
            database.transactionDao.minDate()?.date ?: currentLocalDateTime().date
        mutableStateOf(initial)
    }

    var endDate: LocalDate by savedStateHandle.saveable(stateSaver = LocalDateSaver) {
        val initial = if (database.transactionDao.noTransactions())
            currentLocalDateTime().date
        else
            database.transactionDao.maxDate()?.date ?: currentLocalDateTime().date
        mutableStateOf(initial)
    }

    val dateFormat = exportPreferenceAccessor.exportDateFormatFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "dd.MM.yyyy")

    fun setDateFormat(value: String) = viewModelScope.launch(Dispatchers.IO) {
        exportPreferenceAccessor.setExportDateFormat(value)
    }

    val decimalSeparator = exportPreferenceAccessor.exportDecimalSeparatorFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ".")

    fun setDecimalSeparator(value: String) = viewModelScope.launch(Dispatchers.IO) {
        exportPreferenceAccessor.setExportDecimalSeparator(value)
    }

    val groupSeparator = exportPreferenceAccessor.exportGroupSeparatorFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, " ")

    fun setGroupSeparator(value: String) = viewModelScope.launch(Dispatchers.IO) {
        exportPreferenceAccessor.setExportGroupSeparator(value)
    }

    val fieldsOrder = exportPreferenceAccessor.exportFieldsOrderFlow
        .map { order ->
            if (!order.isNullOrBlank()) {
                val stringMap = MapHelper.unpack(order)
                val list = mutableListOf<Pair<ExportField, Boolean>>()
                for (key in stringMap.keys) {
                    list.add(
                        ExportField.valueOf(key) to java.lang.Boolean.parseBoolean(
                            stringMap[key]
                        )
                    )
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

    fun setFieldsOrder(value: List<Pair<ExportField, Boolean>>) = runBlocking{
        exportPreferenceAccessor.setExportFieldsOrder(value.joinToString("&") { it.first.toString() + "=" + it.second.toString() })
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
                fieldsOrder.first().forEach { map[it.first] = it.second }
                val exporter = CsvDataExporter(
                    map,
                    exportPreferenceAccessor.exportDateFormatFlow.first(),
                    exportPreferenceAccessor.exportDecimalSeparatorFlow.first(),
                    exportPreferenceAccessor.exportGroupSeparatorFlow.first(),
                    database
                )
                FileOutputStream(File(exportFolder, filename)).use { outputStream ->
                    if (allAccounts)
                        exporter.exportAllAccounts(
                            startDate.atTime(0, 0),
                            endDate.atEndOfDay(),
                            outputStream,
                            job
                        )
                    else
                        exporter.exportSingleAccount(
                            startDate.atTime(0, 0),
                            endDate.atEndOfDay(),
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
                    "Filename" to filename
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
                fieldsOrder.first().forEach { map[it.first] = it.second }
                val exporter = ExcelDataExporter(
                    map,
                    database
                )
                FileOutputStream(File(exportFolder, filename)).use { outputStream ->
                    if (allAccounts)
                        exporter.exportAllAccounts(
                            startDate.atTime(0, 0),
                            endDate.atEndOfDay(),
                            outputStream,
                            job
                        )
                    else
                        exporter.exportSingleAccount(
                            startDate.atTime(0, 0),
                            endDate.atEndOfDay(),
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
