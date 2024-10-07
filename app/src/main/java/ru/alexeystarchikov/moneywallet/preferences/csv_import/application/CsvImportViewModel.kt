package ru.alexeystarchikov.moneywallet.preferences.csv_import.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.CsvColumnAnalyzer
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import ru.alexeystarchikov.moneywallet.dataImport.ImportStatistics
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.CsvImportConfigurationStep
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.time.measureTime

@HiltViewModel
class CsvImportViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    override fun onCleared() {
        super.onCleared()
        _inputStream?.close()
        _inputStream = null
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

    private var _inputStream: InputStream? = null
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
    val accounts = mDatabase.accountRepo.all.map { it.toImmutableList() }

    fun init() {
        setStep(CsvImportConfigurationStep.WelcomeAndFileSelect)
    }

    fun goBack() {
        try {
            setStep(CsvImportConfigurationStep.entries[_stepFlow.value.ordinal - 1], true)
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "CSV import - goBack")
            viewModelScope.launch {
                _errorsFlow.emit(e.localizedMessage ?: e.message ?: e.toString())
            }
            goForward()
        }
    }

    fun goForward() {
        try {
            setStep(CsvImportConfigurationStep.entries[_stepFlow.value.ordinal + 1])
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "CSV import - goForward")
            viewModelScope.launch {
                _errorsFlow.emit(e.localizedMessage ?: e.message ?: e.toString())
            }
            goBack()
        }
    }

    fun setClearDatabase(value: Boolean) {
        viewModelScope.launch {
            _clearDatabaseFlow.emit(value)
        }
    }

    fun setSkipFirstRow(value: Boolean) {
        _skipSetted = true
        viewModelScope.launch {
            _skipFirstRowFlow.emit(value)
        }
    }

    fun setSeparator(value: String) {
        viewModelScope.launch {
            _separatorFlow.emit(value)
            _canDoNextFlow.emit(value.isNotBlank())
        }
        if (!_skipSetted)
            analyzeHeaders()
        analyzeColumns()
    }

    var inputStream: InputStream?
        get() = _inputStream
        set(value) {
            val baos = ByteArrayOutputStream()
            // Code simulating the copy
            // You could alternatively use NIO
            // And please, unlike me, do something about the Exceptions :D

            // Code simulating the copy
            // You could alternatively use NIO
            // And please, unlike me, do something about the Exceptions :D
            val buffer = ByteArray(1024)
            var len: Int
            while (value!!.read(buffer).also { len = it } > -1) {
                baos.write(buffer, 0, len)
            }
            baos.flush()
            _inputStream = ByteArrayInputStream(baos.toByteArray())
            _inputStream?.mark(0)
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

    fun setAccount(name: String, value: Account) {
        _accountsMappingFlow.update {
            it
                .map { i -> if (i.sourceName == name) i.copy(existingAccount = value) else i }
                .toImmutableList()
        }
    }

    private fun setStep(value: CsvImportConfigurationStep, backward: Boolean = false) {
        viewModelScope.launch {
            _stepFlow.emit(value)
            checkIfHasNextOrPrev(value)
            if (value == CsvImportConfigurationStep.FileParameters && !backward) {
                // Do not analyze again when came from prev page
                analyzeHeaders()
                analyzeColumns()
            }
            if (value == CsvImportConfigurationStep.AccountSettings && !backward && _accountsMappingFlow.value.isEmpty()) {
                // Do not analyze again when came from prev page
                analyzeAccounts()
            }
            if (value == CsvImportConfigurationStep.ImportProgress && !backward && _accountsMappingFlow.value.isNotEmpty()) {
                // Do not analyze again when came from prev page
                startImport()
            }
            checkIfCanNextOrPrev(value)
        }
    }

    private suspend fun checkIfHasNextOrPrev(step: CsvImportConfigurationStep) {
        _hasPrevFlow.emit(step.ordinal > 0)
        _hasNextFlow.emit(step.ordinal < CsvImportConfigurationStep.entries.size - 1)
    }

    private suspend fun checkIfCanNextOrPrev(step: CsvImportConfigurationStep) {
        when (step) {
            CsvImportConfigurationStep.WelcomeAndFileSelect -> {
                _canDoPrevFlow.emit(false)
                _canDoNextFlow.emit(_inputStream != null)
            }

            CsvImportConfigurationStep.FileParameters -> {
                _canDoPrevFlow.emit(true)
                _canDoNextFlow.emit(_separatorFlow.value.isNotEmpty())
            }

            CsvImportConfigurationStep.AccountSettings -> {
                _canDoPrevFlow.emit(true)
                _canDoNextFlow.emit(_accountsMappingFlow.value.isNotEmpty())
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

    private fun analyzeHeaders() {
        if (_separatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                _inputStream!!.reset()
                val hasHeaders = CsvColumnAnalyzer().hasHeaders(
                    _inputStream!!,
                    _separatorFlow.value
                )
                _skipFirstRowFlow.emit(hasHeaders)
                _accountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
            }
        }
    }

    private fun analyzeColumns() {
        if (_separatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                _inputStream!!.reset()
                val fields = CsvColumnAnalyzer().analyzeColumns(
                    _inputStream!!,
                    _separatorFlow.value
                )
                _fieldsMappingFlow.emit(fields.toImmutableList())
                _accountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
            }
        }
    }

    private fun analyzeAccounts() {
        if (_separatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                _inputStream!!.reset()
                val result = CsvColumnAnalyzer().analyzeAccounts(
                    _inputStream!!,
                    _separatorFlow.value,
                    _skipFirstRowFlow.value,
                    _clearDatabaseFlow.value,
                    _fieldsMappingFlow.value,
                    mDatabase
                )
                _accountsMappingFlow.emit(result.first.toImmutableList())
                checkIfCanNextOrPrev(_stepFlow.value)
                _totalRows = result.second
            }
        }
    }

    private fun startImport() {
        _job = Job()
        CoroutineScope(Dispatchers.IO + _job!!).launch {
            _inputStream!!.reset()
            var importStatistics: ImportStatistics? = null
            try {
                mDatabase.runInTransaction {
                    val duration = measureTime {
                        val importer = CsvDataImporter()
                        setImportProgress(0)
                        setImportStatus(ImportProgressStatus.ImportingAccounts)
                        importer.importAccounts(mDatabase, _accountsMappingFlow.value, _job!!)

                        setImportStatus(ImportProgressStatus.ImportingTransactions)
                        importStatistics = importer.importTransactions(
                            _inputStream!!,
                            _skipFirstRowFlow.value,
                            _separatorFlow.value.first(),
                            mDatabase,
                            _accountsMappingFlow.value,
                            _fieldsMappingFlow.value,
                            _job!!
                        ) {
                            setImportProgress((it.toFloat() / _totalRows * 100.0).toInt())
                        }
                    }
                    importStatistics?.duration = duration
                }
            } catch (e: Throwable) {
                CrashesHelper.logError(e, "CSV import process")
                _errorsFlow.emit(e.localizedMessage ?: e.message ?: e.toString())
            } finally {
                _job?.cancel()
                _job = null
                _resultsFlow.emit(importStatistics)
                setStep(CsvImportConfigurationStep.Finish)
                if (importStatistics?.anyChange() == true)
                    GlobalBus.post(DataChangeNotification("Transaction", null))
            }
        }
    }

    private fun setImportStatus(value: ImportProgressStatus) {
        viewModelScope.launch {
            _importStatusFlow.emit(value)
        }
    }

    private fun setImportProgress(value: Int) {
        viewModelScope.launch {
            _importProgressFlow.emit(value)
        }
    }
}
