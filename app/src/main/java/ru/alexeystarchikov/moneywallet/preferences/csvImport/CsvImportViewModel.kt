package ru.alexeystarchikov.moneywallet.preferences.csvImport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.inject.Inject
import kotlin.time.ExperimentalTime
import kotlin.time.measureTime

@HiltViewModel
class CsvImportViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    override fun onCleared() {
        super.onCleared()
        mInputStream?.close()
        mInputStream = null
    }

    private val mHasNextFlow = MutableStateFlow(false)
    private val mHasPrevFlow = MutableStateFlow(false)
    private val mCanDoNextFlow = MutableStateFlow(false)
    private val mCanDoPrevFlow = MutableStateFlow(false)
    private val mStepFlow = MutableStateFlow(CsvImportConfigurationStep.WelcomeAndFileSelect)
    private val mClearDatabaseFlow = MutableStateFlow(false)
    private val mSkipFirstRowFlow = MutableStateFlow(false)
    private var mSkipSetted = false
    private val mSeparatorFlow = MutableStateFlow(",")
    private val mFieldsMappingFlow = MutableStateFlow(emptyList<FieldPositionInfo>().toImmutableList())
    private val mAccountsMappingFlow = MutableStateFlow(emptyList<ImportAccountInfo>().toImmutableList())
    private val mImportStatusFlow = MutableStateFlow(ImportProgressStatus.None)
    private val mImportProgressFlow = MutableStateFlow(0)
    private val mResultsFlow = MutableStateFlow<ImportStatistics?>(null)
    private val mErrorsFlow = MutableStateFlow("")

    private var mInputStream: InputStream? = null
    private var mTotalRows: Int = 0
    private var mJob: Job? = null

    val hasNext = mHasNextFlow.asStateFlow()
    val hasPrev = mHasPrevFlow.asStateFlow()
    val canDoNext = mCanDoNextFlow.asStateFlow()
    val canDoPrev = mCanDoPrevFlow.asStateFlow()
    val stage = mStepFlow.asStateFlow()
    val clearDatabase = mClearDatabaseFlow.asStateFlow()
    val skipFirstRow = mSkipFirstRowFlow.asStateFlow()
    val separator = mSeparatorFlow.asStateFlow()
    val fieldsMapping = mFieldsMappingFlow.asStateFlow()
    val accountsMapping = mAccountsMappingFlow.asStateFlow()
    val importStatus = mImportStatusFlow.asStateFlow()
    val importProgress = mImportProgressFlow.asStateFlow()
    val results = mResultsFlow.asStateFlow()
    val errors = mErrorsFlow.asStateFlow()

    fun init() {
        setStep(CsvImportConfigurationStep.WelcomeAndFileSelect)
    }

    fun goBack() {
        setStep(CsvImportConfigurationStep.entries[mStepFlow.value.ordinal - 1], true)
    }

    fun goForward() {
        setStep(CsvImportConfigurationStep.entries[mStepFlow.value.ordinal + 1])
    }

    fun setClearDatabase(value: Boolean) {
        viewModelScope.launch {
            mClearDatabaseFlow.emit(value)
        }
    }

    fun setSkipFirstRow(value: Boolean) {
        mSkipSetted = true
        viewModelScope.launch {
            mSkipFirstRowFlow.emit(value)
        }
    }

    fun setSeparator(value: String) {
        viewModelScope.launch {
            mSeparatorFlow.emit(value)
            mCanDoNextFlow.emit(value.isNotBlank())
        }
        if (!mSkipSetted)
            analyzeHeaders()
        analyzeColumns()
    }

    var inputStream: InputStream?
        get() = mInputStream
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
            mInputStream = ByteArrayInputStream(baos.toByteArray())
            mInputStream?.mark(0)
            mSkipSetted = false
            goForward()
        }

    private fun setStep(value: CsvImportConfigurationStep, backward: Boolean = false) {
        viewModelScope.launch {
            mStepFlow.emit(value)
            checkIfHasNextOrPrev(value)
            if (value == CsvImportConfigurationStep.FileParameters && !backward) {
                // Do not analyze again when came from prev page
                analyzeHeaders()
                analyzeColumns()
            }
            if (value == CsvImportConfigurationStep.AccountSettings && !backward && mAccountsMappingFlow.value.isEmpty()) {
                // Do not analyze again when came from prev page
                analyzeAccounts()
            }
            if (value == CsvImportConfigurationStep.ImportProgress && !backward && mAccountsMappingFlow.value.isNotEmpty()) {
                // Do not analyze again when came from prev page
                startImport()
            }
            checkIfCanNextOrPrev(value)
        }
    }

    private suspend fun checkIfHasNextOrPrev(step: CsvImportConfigurationStep) {
        mHasPrevFlow.emit(step.ordinal > 0)
        mHasNextFlow.emit(step.ordinal < CsvImportConfigurationStep.entries.size - 1)
    }

    private suspend fun checkIfCanNextOrPrev(step: CsvImportConfigurationStep) {
        when (step) {
            CsvImportConfigurationStep.WelcomeAndFileSelect -> {
                mCanDoPrevFlow.emit(false)
                mCanDoNextFlow.emit(mInputStream != null)
            }
            CsvImportConfigurationStep.FileParameters -> {
                mCanDoPrevFlow.emit(true)
                mCanDoNextFlow.emit(mSeparatorFlow.value.isNotEmpty())
            }
            CsvImportConfigurationStep.AccountSettings -> {
                mCanDoPrevFlow.emit(true)
                mCanDoNextFlow.emit(mAccountsMappingFlow.value.isNotEmpty())
            }
            CsvImportConfigurationStep.ImportProgress -> {
                mCanDoPrevFlow.emit(mJob == null)
                mCanDoNextFlow.emit(false)
            }
            CsvImportConfigurationStep.Finish -> {
                mCanDoPrevFlow.emit(false)
                mCanDoNextFlow.emit(false)
            }
        }
    }

    private fun analyzeHeaders() {
        if (mSeparatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                mInputStream!!.reset()
                val hasHeaders = CsvColumnAnalyzer().hasHeaders(
                    mInputStream!!,
                    mSeparatorFlow.value
                )
                mSkipFirstRowFlow.emit(hasHeaders)
                mAccountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
            }
        }
    }

    private fun analyzeColumns() {
        if (mSeparatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                mInputStream!!.reset()
                val fields = CsvColumnAnalyzer().analyzeColumns(
                    mInputStream!!,
                    mSeparatorFlow.value
                )
                mFieldsMappingFlow.emit(fields.toImmutableList())
                mAccountsMappingFlow.emit(emptyList<ImportAccountInfo>().toImmutableList())
            }
        }
    }

    private fun analyzeAccounts() {
        if (mSeparatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                mInputStream!!.reset()
                val result = CsvColumnAnalyzer().analyzeAccounts(
                    mInputStream!!,
                    mSeparatorFlow.value,
                    mSkipFirstRowFlow.value,
                    mClearDatabaseFlow.value,
                    mFieldsMappingFlow.value,
                    mDatabase
                )
                mAccountsMappingFlow.emit(result.first.toImmutableList())
                checkIfCanNextOrPrev(mStepFlow.value)
                mTotalRows = result.second
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun startImport() {
        mJob = Job()
        CoroutineScope(Dispatchers.IO + mJob!!).launch {
            mInputStream!!.reset()
            var importStatistics: ImportStatistics? = null
            try {
                mDatabase.runInTransaction {
                    val duration = measureTime {
                        val importer = CsvDataImporter()
                        setImportProgress(0)
                        setImportStatus(ImportProgressStatus.ImportingAccounts)
                        importer.importAccounts(mDatabase, mAccountsMappingFlow.value, mJob!!)

                        setImportStatus(ImportProgressStatus.ImportingTransactions)
                        importStatistics = importer.importTransactions(
                            mInputStream!!,
                            mSkipFirstRowFlow.value,
                            mSeparatorFlow.value.first(),
                            mDatabase,
                            mAccountsMappingFlow.value,
                            mFieldsMappingFlow.value,
                            mJob!!
                        ) {
                            setImportProgress((it.toFloat() / mTotalRows * 100.0).toInt())
                        }
                    }
                    importStatistics?.duration = duration
                }
            } catch (e: Throwable) {
                CrashesHelper.logError(e, "CSV import process")
                mErrorsFlow.emit(e.localizedMessage ?: e.message ?: e.toString())
            } finally {
                mJob?.cancel()
                mJob = null
                mResultsFlow.emit(importStatistics)
                setStep(CsvImportConfigurationStep.Finish)
                if (importStatistics?.anyChange() == true)
                    GlobalBus.post(DataChangeNotification("Transaction", null))
            }
        }
    }

    private fun setImportStatus(value: ImportProgressStatus) {
        viewModelScope.launch {
            mImportStatusFlow.emit(value)
        }
    }

    private fun setImportProgress(value: Int) {
        viewModelScope.launch {
            mImportProgressFlow.emit(value)
        }
    }
}
