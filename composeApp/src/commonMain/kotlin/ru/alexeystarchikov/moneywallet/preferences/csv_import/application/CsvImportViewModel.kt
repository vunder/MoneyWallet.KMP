package ru.alexeystarchikov.moneywallet.preferences.csv_import.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.io.RawSource
import kotlinx.io.Source
import kotlinx.io.buffered
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.application.observeAccountPickerItems
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.CsvColumnAnalyzer
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import ru.alexeystarchikov.moneywallet.dataImport.ImportStatistics
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.CsvImportConfigurationStep
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.time.measureTime
import kotlin.uuid.Uuid

class CsvImportViewModel(
    private val mDatabase: IMoneyWalletDatabase,
    private val exportPreferenceAccessor: DataExportPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform,
    private val crashLogger: CrashLogger
) : ViewModel() {
    override fun onCleared() {
        super.onCleared()
        _inputSource?.close()
        _inputSource = null
    }

    private val _hasNextFlow = MutableStateFlow(false)
    private val _hasPrevFlow = MutableStateFlow(false)
    private val _canDoNextFlow = MutableStateFlow(false)
    private val _canDoPrevFlow = MutableStateFlow(false)
    private val _stepFlow = MutableStateFlow(CsvImportConfigurationStep.WelcomeAndFileSelect)
    private val _clearDatabaseFlow = MutableStateFlow(false)
    private val _skipFirstRowFlow = MutableStateFlow(false)
    private var _skipSetted = false
    private val _separatorFlow = MutableStateFlow(",")
    private val _fieldsMappingFlow =
        MutableStateFlow(emptyList<FieldPositionInfo>().toImmutableList())
    private val _accountsMappingFlow =
        MutableStateFlow(emptyList<ImportAccountInfo>().toImmutableList())
    private val _importStatusFlow = MutableStateFlow(ImportProgressStatus.None)
    private val _importProgressFlow = MutableStateFlow(0)
    private val _resultsFlow = MutableStateFlow<ImportStatistics?>(null)
    private val _errorsFlow = MutableStateFlow("")

    private var _inputSource: Source? = null
    private var _totalRows: Int = 0
    private var _job: Job? = null

    val hasNext = _hasNextFlow.asStateFlow()
    val hasPrev = _hasPrevFlow.asStateFlow()
    val canDoNext = _canDoNextFlow.asStateFlow()
    val canDoPrev = _canDoPrevFlow.asStateFlow()
    val stage = _stepFlow.asStateFlow()
    val clearDatabase = _clearDatabaseFlow.asStateFlow()
    val skipFirstRow = _skipFirstRowFlow.asStateFlow()
    val separator = _separatorFlow.asStateFlow()
    val fieldsMapping = _fieldsMappingFlow.asStateFlow()
    val accountsMapping = _accountsMappingFlow.asStateFlow()
    val importStatus = _importStatusFlow.asStateFlow()
    val importProgress = _importProgressFlow.asStateFlow()
    val results = _resultsFlow.asStateFlow()
    val errors = _errorsFlow.asStateFlow()

    val currencies = mDatabase.currencyRepo.observeAll.map { it.toImmutableList() }
    val accountPickerItems =
        mDatabase.observeAccountPickerItems(platform, transactionPreferenceAccessor.preserveDecimalsFlow)

    fun init() = viewModelScope.launch {
        setStep(CsvImportConfigurationStep.WelcomeAndFileSelect)
    }

    fun goBack() {
        val errorHandler = CoroutineExceptionHandler { _, err ->
            crashLogger.logError(err, "CSV import - goBack")
            runBlocking {
                _errorsFlow.emit(err.message ?: err.toString())
            }
            goForward()
        }

        viewModelScope.launch(errorHandler) {
            setStep(CsvImportConfigurationStep.entries[_stepFlow.first().ordinal - 1], true)
        }
    }

    fun goForward() {
        val errorHandler = CoroutineExceptionHandler { _, err ->
            crashLogger.logError(err, "CSV import - goForward")
            runBlocking {
                _errorsFlow.emit(err.message ?: err.toString())
            }
            goBack()
        }
        viewModelScope.launch(errorHandler) {
            setStep(CsvImportConfigurationStep.entries[_stepFlow.first().ordinal + 1])
        }
    }

    fun setClearDatabase(value: Boolean) =
        viewModelScope.launch {
            _clearDatabaseFlow.emit(value)
        }

    fun setSkipFirstRow(value: Boolean) =
        viewModelScope.launch {
            _skipSetted = true
            _skipFirstRowFlow.emit(value)
        }

    fun setSeparator(value: String) =
        viewModelScope.launch {
            _separatorFlow.emit(value)
            _canDoNextFlow.emit(value.isNotBlank())
            if (!_skipSetted)
                analyzeHeaders()
            analyzeColumns()
        }

    var inputStream: RawSource?
        get() = _inputSource
        set(value) {
            _inputSource = value?.buffered()
            _skipSetted = false
            goForward()
        }

    fun setUseExisting(name: String, value: Boolean) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(useExistingAccount = value) else i }
                .toImmutableList()
        }
    }

    fun setAccountType(name: String, value: AccountType) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(type = value) else i }
                .toImmutableList()
        }
    }

    fun setAccountName(name: String, value: String) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(name = value) else i }
                .toImmutableList()
        }
    }

    fun setAccountCurrency(name: String, value: Currency) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(currency = value) else i }
                .toImmutableList()
        }
    }

    fun setAccountDescription(name: String, value: String) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(description = value) else i }
                .toImmutableList()
        }
    }

    fun setStartBalance(name: String, value: BigDecimal) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(startBalance = value) else i }
                .toImmutableList()
        }
    }

    fun setAccount(name: String, accountId: Uuid) =
        viewModelScope.launch {
            val account = mDatabase.accountRepo.all.first().firstOrNull { it.id == accountId }
                ?: return@launch
            _accountsMappingFlow.update {
                it
                    .map { i -> if (i.sourceName == name) i.copy(existingAccount = account) else i }
                    .toImmutableList()
            }
        }

    private suspend fun setStep(value: CsvImportConfigurationStep, backward: Boolean = false) {
        _stepFlow.emit(value)
        checkIfHasNextOrPrev(value)
        if (value == CsvImportConfigurationStep.FileParameters && !backward) {
            // Do not analyze again when came from prev page
            analyzeHeaders()
            analyzeColumns()
        }
        if (value == CsvImportConfigurationStep.AccountSettings && !backward && _accountsMappingFlow.first()
                .isEmpty()
        ) {
            // Do not analyze again when came from prev page
            analyzeAccounts()
        }
        if (value == CsvImportConfigurationStep.ImportProgress && !backward && _accountsMappingFlow.first()
                .isNotEmpty()
        ) {
            // Do not analyze again when came from prev page
            startImport()
        }
        checkIfCanNextOrPrev(_stepFlow.value) // step may have moved on (e.g. to Finish on error)
    }

    private suspend fun checkIfHasNextOrPrev(step: CsvImportConfigurationStep) {
        _hasPrevFlow.emit(step.ordinal > 0)
        _hasNextFlow.emit(step.ordinal < CsvImportConfigurationStep.entries.size - 1)
    }

    private suspend fun checkIfCanNextOrPrev(step: CsvImportConfigurationStep) {
        when (step) {
            CsvImportConfigurationStep.WelcomeAndFileSelect -> {
                _canDoPrevFlow.emit(false)
                _canDoNextFlow.emit(_inputSource != null)
            }

            CsvImportConfigurationStep.FileParameters -> {
                _canDoPrevFlow.emit(true)
                _canDoNextFlow.emit(_separatorFlow.first().isNotEmpty())
            }

            CsvImportConfigurationStep.AccountSettings -> {
                _canDoPrevFlow.emit(true)
                _canDoNextFlow.emit(_accountsMappingFlow.first().isNotEmpty())
            }

            CsvImportConfigurationStep.ImportProgress -> {
                _canDoPrevFlow.emit(_job == null)
                _canDoNextFlow.emit(false)
            }

            CsvImportConfigurationStep.Finish -> {
                _canDoPrevFlow.emit(false)
                _canDoNextFlow.emit(false)
            }
        }
    }

    private suspend fun analyzeHeaders() {
        if (_separatorFlow.first().isNotBlank()) {
            val hasHeaders = CsvColumnAnalyzer().hasHeaders(
                _inputSource!!.peek(),
                _separatorFlow.first()
            )
            _skipFirstRowFlow.emit(hasHeaders)
            _accountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
        }
    }

    private suspend fun analyzeColumns() {
        if (_separatorFlow.first().isNotBlank()) {
            val fields = CsvColumnAnalyzer().analyzeColumns(
                _inputSource!!.peek(),
                _separatorFlow.first()
            )
            _fieldsMappingFlow.emit(fields.toImmutableList())
            _accountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
        }
    }

    private suspend fun analyzeAccounts() {
        if (_separatorFlow.first().isNotBlank()) {
            try {
                val result = CsvColumnAnalyzer().analyzeAccounts(
                    _inputSource!!.peek(),
                    _separatorFlow.first(),
                    _skipFirstRowFlow.first(),
                    _clearDatabaseFlow.first(),
                    _fieldsMappingFlow.first(),
                    mDatabase
                )
                _accountsMappingFlow.emit(result.first.toImmutableList())
                checkIfCanNextOrPrev(_stepFlow.first())
                _totalRows = result.second
            } catch (ex: Throwable) {
                crashLogger.logError(ex, "CsvImportViewModel.analyzeAccounts")
                _errorsFlow.emit(ex.message ?: ex.toString())
                _job?.cancel()
                _job = null
                _resultsFlow.emit(null)
                setStep(CsvImportConfigurationStep.Finish)
            }
        }
    }

    private fun startImport() {
        _job = Job()
        CoroutineScope(Dispatchers.IO + _job!!).launch {
            var importStatistics: ImportStatistics? = null
            try {
                mDatabase.runInTransaction {
                    val duration = measureTime {
                        val importer = CsvDataImporter(exportPreferenceAccessor.exportDateFormatFlow.first())
                        setImportProgress(0)
                        if (_clearDatabaseFlow.first())
                            mDatabase.clearAllExceptCurrencies()
                        setImportStatus(ImportProgressStatus.ImportingAccounts)
                        importer.importAccounts(mDatabase, _accountsMappingFlow.first(), _job!!)

                        setImportStatus(ImportProgressStatus.ImportingTransactions)
                        importStatistics = importer.importTransactions(
                            _inputSource!!,
                            _skipFirstRowFlow.first(),
                            _separatorFlow.first().first(),
                            mDatabase,
                            _accountsMappingFlow.first(),
                            _fieldsMappingFlow.first(),
                            _job!!
                        ) {
                            setImportProgress((it.toFloat() / _totalRows * 100.0).toInt())
                        }
                    }
                    importStatistics?.duration = duration
                }
            } catch (e: Throwable) {
                crashLogger.logError(e, "CSV import process")
                _errorsFlow.emit(e.message ?: e.toString())
            } finally {
                _job?.cancel()
                _job = null
                _resultsFlow.emit(importStatistics)
                setStep(CsvImportConfigurationStep.Finish)
                if (_clearDatabaseFlow.value || importStatistics?.anyChange() == true)
                    GlobalBus.post(DataChangeNotification("Transaction", null))
            }
        }
    }

    private suspend fun setImportStatus(value: ImportProgressStatus) {
        _importStatusFlow.emit(value)
    }

    private suspend fun setImportProgress(value: Int) {
        _importProgressFlow.emit(value)
    }

    fun setNewFieldPosition(position: FieldPositionInfo, field: DataField) {
        _fieldsMappingFlow.update { list ->
            val pos = list.indexOf(position)
            if (pos < 0) list
            else list.toMutableList().apply { this[pos] = this[pos].copy(field = field) }.toImmutableList()
        }
    }
}
