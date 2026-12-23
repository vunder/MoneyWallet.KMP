package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemPathSeparator
import kotlinx.io.readByteArray
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataExport.CsvDataExporter
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.dataExport.buildExcelDataExporter
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.helpers.atEndOfDay
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.database.domain.ExportType
import ru.alexeystarchikov.moneywallet.services.TempFileSaver
import ru.alexeystarchikov.moneywallet.toImmutableList

class ExportToDataViewModel(
    private val database: IMoneyWalletDatabase,
    private val exportPreferenceAccessor: DataExportPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val savedStateHandle: SavedStateHandle,
    private val accountModelFactory: AccountUiModelFactory,
    private val fileManager: FileManager,
    private val crashLogger: CrashLogger,
    private val tempFileSaver: TempFileSaver
) : ViewModel() {
    private val _allAccountsFlow = MutableStateFlow(true)
    private val _selectedAccount = MutableStateFlow<AccountUiModel?>(null)
    private val _dataExportStateFlow = MutableStateFlow<DataExportState>(DataExportState.None)
    private val localDateFormat = LocalDate.Format {
        day()
        char('.')
        monthNumber()
        char('.')
        year()
    }
    private val localDateTimeFormat = LocalDateTime.Format {
        day(Padding.ZERO)
        char('-')
        monthNumber(Padding.ZERO)
        char('-')
        year(Padding.ZERO)
        char(' ')
        hour(Padding.ZERO)
        char('-')
        minute(Padding.ZERO)
        char('-')
        second(Padding.ZERO)
//        byUnicodePattern("dd-MM-yyyy HH-mm-ss")
    }

    val allAccounts = _allAccountsFlow.asStateFlow()

    fun setAllAccounts(value: Boolean) =
        _allAccountsFlow.update { value }

    val accounts = combine(
        database.accountRepo.allWithBalance,
        database.currencyRepo.observeAll
            .map { list -> list.associateBy { it.id } },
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

    val startDate = savedStateHandle.getStateFlow(
        "startDate",
        localDateFormat.format(currentLocalDateTime().date)
    )
    val startDateValue get() = localDateFormat.parse(startDate.value)
    fun setStartDate(value: LocalDate) =
        savedStateHandle.set("startDate", localDateFormat.format(value))

    val endDate = savedStateHandle.getStateFlow(
        "endDate",
        localDateFormat.format(currentLocalDateTime().date)
    )
    val endDateValue get() = localDateFormat.parse(endDate.value)
    fun setEndDate(value: LocalDate) =
        savedStateHandle.set("endDate", localDateFormat.format(value))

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
                val result = order.split('&')
                    .map { it.split('=') }
                    .filter { it.size == 2 }
                    .map { values ->
                        val key = ExportField.valueOf(values[0])
                        val flag = values[1].toBoolean()
                        key to flag
                    }
                    .toMutableList()
                ExportField.entries.filterNot { result.any { x -> x.first == it } }
                    .forEach { result.add(it to true) }
                result
            } else {
                ExportField.entries.map { it to true }
            }
        }

    fun setFieldsOrder(value: List<Pair<ExportField, Boolean>>) = runBlocking {
        exportPreferenceAccessor.setExportFieldsOrder(value.joinToString("&") { it.first.toString() + "=" + it.second.toString() })
    }

    val dataExportState = _dataExportStateFlow.asStateFlow()

    fun launchCsvExport() {
        val job = Job()
        val allAccounts = _allAccountsFlow.value
        val account = selectedAccount.value

        if (allAccounts)
            _dataExportStateFlow.update {
                DataExportState.ExportingAllAccounts(job, ExportType.CsvExport)
            }
        else
            _dataExportStateFlow.update {
                DataExportState.ExportingSingleAccount(job, ExportType.CsvExport, account.name)
            }
        CoroutineScope(Dispatchers.IO + job).launch {
            val exportFolder = fileManager.getExportsFolder()
            if (!SystemFileSystem.exists(exportFolder)) {
                try {
                    SystemFileSystem.createDirectories(exportFolder)
                } catch (ex: Throwable) {
                    Log.e("", "Error creating folder", ex)
                    job.complete()
                    _dataExportStateFlow.update { DataExportState.None }
                    return@launch
                }
            } else {
                val files = SystemFileSystem.list(exportFolder)
                for (file in files) {
                    try {
                        SystemFileSystem.delete(file)
                    } catch (ex: Throwable) {
                        Log.e(
                            this::class.simpleName ?: "",
                            "Not able to delete file " + file.name,
                            ex
                        )
                    }
                }
            }

            val filename = (
                    if (allAccounts)
                        "MoneyWallet ${localDateTimeFormat.format(currentLocalDateTime())}"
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
                    database,
                    currentPlatform
                )
                SystemFileSystem.sink(Path(exportFolder, filename)).use { sink ->
                    val sDate = startDateValue
                    val eDate = endDateValue
                    sink.buffered().use { bSink ->
                        if (allAccounts)
                            exporter.exportAllAccounts(
                                sDate.atTime(0, 0),
                                eDate.atEndOfDay(),
                                bSink,
                                job
                            )
                        else
                            exporter.exportSingleAccount(
                                sDate.atTime(0, 0),
                                eDate.atEndOfDay(),
                                account.id,
                                bSink,
                                job
                            )
                        bSink.flush()
                    }
                }

                if (job.isActive) {
                    _dataExportStateFlow.update {
                        DataExportState.ExportCompleted(
                            Path(exportFolder, filename),
                            ExportType.CsvExport
                        )
                    }
                } else {
                    if (SystemFileSystem.exists(Path(exportFolder, filename)))
                        SystemFileSystem.delete(Path(exportFolder, filename))
                    _dataExportStateFlow.update { DataExportState.None }
                }
            } catch (_: CancellationException) {
                if (SystemFileSystem.exists(Path(exportFolder, filename)))
                    SystemFileSystem.delete(Path(exportFolder, filename))
                _dataExportStateFlow.update { DataExportState.None }
            } catch (e: Exception) {
                job.cancel()
                if (SystemFileSystem.exists(Path(exportFolder, filename)))
                    SystemFileSystem.delete(Path(exportFolder, filename))
                val properties = mutableMapOf(
                    "Source" to "CsvExport",
                    "AllAccounts" to allAccounts.toString(),
                    "startDate" to startDate.value,
                    "endDate" to endDate.value,
                    "Filename" to filename,
                    "exportFolder" to getPath(exportFolder)
                )
                crashLogger.logError(e, properties)

                _dataExportStateFlow.update {
                    DataExportState.ExportError(
                        e.message ?: e::class.simpleName ?: "",
                        ExportType.CsvExport
                    )
                }
            }
        }
    }

    fun launchExcelExport() {
        val job = Job()
        val allAccounts = _allAccountsFlow.value
        val account = selectedAccount.value

        if (allAccounts)
            _dataExportStateFlow.update {
                DataExportState.ExportingAllAccounts(job, ExportType.ExcelExport)
            }
        else
            _dataExportStateFlow.update {
                DataExportState.ExportingSingleAccount(job, ExportType.ExcelExport, account.name)
            }
        CoroutineScope(Dispatchers.IO + job).launch {
            val exportFolder = fileManager.getExportsFolder()
            if (!SystemFileSystem.exists(exportFolder)) {
                try {
                    SystemFileSystem.createDirectories(exportFolder)
                } catch (ex: Throwable) {
                    Log.e("", "Error creating folder", ex)
                    job.complete()
                    _dataExportStateFlow.update { DataExportState.None }
                    return@launch
                }
            } else {
                val files = SystemFileSystem.list(exportFolder)
                for (file in files) {
                    try {
                        SystemFileSystem.delete(file)
                    } catch (ex: Throwable) {
                        Log.e(
                            this@ExportToDataViewModel::class.simpleName ?: "",
                            "Not able to delete file " + file.name,
                            ex
                        )
                    }
                }
            }

            val filename = (
                    if (allAccounts)
                        "MoneyWallet ${localDateTimeFormat.format(currentLocalDateTime())}"
                    else
                        account.name
                    ) + ".xlsx"

            try {
                val map = LinkedHashMap<ExportField, Boolean>()
                fieldsOrder.first().forEach { map[it.first] = it.second }
                val exporter = buildExcelDataExporter(
                    map,
                    database,
                    crashLogger
                )
                SystemFileSystem.sink(Path(exportFolder, filename)).use { sink ->
                    val sDate = startDateValue
                    val eDate = endDateValue
                    sink.buffered().use { bSink ->
                        if (allAccounts)
                            exporter.exportAllAccounts(
                                sDate.atTime(0, 0),
                                eDate.atEndOfDay(),
                                bSink,
                                job
                            )
                        else
                            exporter.exportSingleAccount(
                                sDate.atTime(0, 0),
                                eDate.atEndOfDay(),
                                account.id,
                                bSink,
                                job
                            )
                        bSink.flush()
                    }
                }

                if (job.isActive) {
                    val exportedFile = Path(exportFolder, filename)
                    if (!isValidXlsxArchive(exportedFile)) {
                        if (SystemFileSystem.exists(exportedFile)) {
                            SystemFileSystem.delete(exportedFile)
                        }
                        throw IllegalStateException("Generated xlsx failed integrity check")
                    }
                    _dataExportStateFlow.update {
                        DataExportState.ExportCompleted(
                            exportedFile,
                            ExportType.ExcelExport
                        )
                    }
                } else {
                    if (SystemFileSystem.exists(Path(exportFolder, filename)))
                        SystemFileSystem.delete(Path(exportFolder, filename))
                    _dataExportStateFlow.update { DataExportState.None }
                }
            } catch (_: CancellationException) {
                if (SystemFileSystem.exists(Path(exportFolder, filename)))
                    SystemFileSystem.delete(Path(exportFolder, filename))
                _dataExportStateFlow.update { DataExportState.None }
            } catch (e: Exception) {
                job.cancel()
                if (SystemFileSystem.exists(Path(exportFolder, filename)))
                    SystemFileSystem.delete(Path(exportFolder, filename))
                val properties = mutableMapOf(
                    "Source" to "ExcelExport",
                    "AllAccounts" to allAccounts.toString(),
                    "startDate" to startDate.value,
                    "endDate" to endDate.value,
                    "Filename" to filename,
                    "exportFolder" to getPath(exportFolder)
                )
                crashLogger.logError(e, properties)

                _dataExportStateFlow.update {
                    DataExportState.ExportError(
                        e.message ?: e::class.simpleName ?: "",
                        ExportType.ExcelExport
                    )
                }
            }
        }
    }

    /** Offers the exported file for saving once, however many times the UI asks for it. */
    fun saveExportedFile(completed: DataExportState.ExportCompleted) {
        if (_dataExportStateFlow.compareAndSet(completed, DataExportState.None))
            // Not viewModelScope: Android may destroy the screen while the save dialog is open
            CoroutineScope(Dispatchers.Main).launch {
                tempFileSaver.save(completed.file, SavedFileKind.Export)
            }
    }

    fun getPath(path: Path): String =
        (path.parent?.let { getPath(it) + SystemPathSeparator } ?: "") + path.name

    private fun isValidXlsxArchive(path: Path): Boolean {
        if (!SystemFileSystem.exists(path)) {
            return false
        }
        return try {
            val signature = SystemFileSystem.source(path).buffered().use { source ->
                source.readByteArray(4)
            }
            signature.size == 4 &&
                    signature[0] == 'P'.code.toByte() &&
                    signature[1] == 'K'.code.toByte() &&
                    signature[2] == 0x03.toByte() &&
                    signature[3] == 0x04.toByte()
        } catch (_: Throwable) {
            false
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            database.transactionDao.minDate()?.let {
                savedStateHandle["startDate"] = localDateFormat.format(it.date)
            }
            database.transactionDao.maxDate()?.let {
                savedStateHandle["endDate"] = localDateFormat.format(it.date)
            }
        }
    }
}
