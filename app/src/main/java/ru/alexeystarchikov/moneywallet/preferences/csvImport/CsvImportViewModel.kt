package ru.alexeystarchikov.moneywallet.preferences.csvImport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.CsvColumnAnalyzer
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.inject.Inject

@HiltViewModel
class CsvImportViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    override fun onCleared() {
        super.onCleared()
        mInputStream?.close()
        mInputStream = null
    }

    private var mStage: CsvImportState = CsvImportState.WelcomeAndFileSelect
    private val mHasNextFlow = MutableStateFlow(false)
    private val mHasPrevFlow = MutableStateFlow(false)
    private val mCanDoNextFlow = MutableStateFlow(false)
    private val mCanDoPrevFlow = MutableStateFlow(false)
    private val mStageFlow = MutableStateFlow(CsvImportState.WelcomeAndFileSelect)
    private val mClearDatabaseFlow = MutableStateFlow(false)
    private val mSkipFirstRowFlow = MutableStateFlow(false)
    private var mSkipSetted = false
    private val mSeparatorFlow = MutableStateFlow(",")
    private val mFieldsMappingFlow = MutableStateFlow(emptyList<FieldPositionInfo>())
    private val mAccountsMappingFlow = MutableStateFlow(emptyList<ImportAccountInfo>())

    private var mInputStream: InputStream? = null
    private var mJob: Job? = null

    val hasNext = mHasNextFlow.asStateFlow()
    val hasPrev = mHasPrevFlow.asStateFlow()
    val canDoNext = mCanDoNextFlow.asStateFlow()
    val canDoPrev = mCanDoPrevFlow.asStateFlow()
    val stage = mStageFlow.asStateFlow()
    val clearDatabase = mClearDatabaseFlow.asStateFlow()
    val skipFirstRow = mSkipFirstRowFlow.asStateFlow()
    val separator = mSeparatorFlow.asStateFlow()
    val fieldsMapping = mFieldsMappingFlow.asStateFlow()
    val accountsMapping = mAccountsMappingFlow.asStateFlow()

    fun init() {
        setStage(CsvImportState.WelcomeAndFileSelect)
    }

    fun goBack() {
        setStage(CsvImportState.values()[mStage.ordinal - 1], true)
    }

    fun goForward() {
        setStage(CsvImportState.values()[mStage.ordinal + 1])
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

    private fun setStage(value: CsvImportState, backward: Boolean = false) {
        mStage = value
        viewModelScope.launch {
            mStageFlow.emit(mStage)
            checkIfHasNextOrPrev()
            if (mStage == CsvImportState.FileParameters && !backward) {
                // Do not analyze again when came from prev page
                analyzeHeaders()
                analyzeColumns()
            }
            if (mStage == CsvImportState.AccountSettings && !backward && mAccountsMappingFlow.value.isEmpty()) {
                // Do not analyze again when came from prev page
                analyzeAccounts()
            }
            if (mStage == CsvImportState.ImportProgress && !backward && mAccountsMappingFlow.value.isNotEmpty()) {
                // Do not analyze again when came from prev page
                startImport()
            }
            checkIfCanNextOrPrev()
        }
    }

    private suspend fun checkIfHasNextOrPrev() {
        mHasPrevFlow.emit(mStage.ordinal > 0)
        mHasNextFlow.emit(mStage.ordinal < CsvImportState.values().size - 1)
    }

    private suspend fun checkIfCanNextOrPrev() {
        when (mStage) {
            CsvImportState.WelcomeAndFileSelect -> {
                mCanDoPrevFlow.emit(false)
                mCanDoNextFlow.emit(mInputStream != null)
            }
            CsvImportState.FileParameters -> {
                mCanDoPrevFlow.emit(true)
                mCanDoNextFlow.emit(mSeparatorFlow.value.isNotEmpty())
            }
            CsvImportState.AccountSettings -> {
                mCanDoPrevFlow.emit(true)
                mCanDoNextFlow.emit(mAccountsMappingFlow.value.isNotEmpty())
            }
            CsvImportState.ImportProgress -> {
                mCanDoPrevFlow.emit(mJob == null)
                mCanDoNextFlow.emit(false)
            }
            CsvImportState.Finish -> {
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
                mAccountsMappingFlow.emit(emptyList())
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
                mFieldsMappingFlow.emit(fields)
                mAccountsMappingFlow.emit(emptyList())
            }
        }
    }

    private fun analyzeAccounts() {
        if (mSeparatorFlow.value.isNotBlank()) {
            viewModelScope.launch {
                mInputStream!!.reset()
                val accounts = CsvColumnAnalyzer().analyzeAccounts(
                    mInputStream!!,
                    mSeparatorFlow.value,
                    mSkipFirstRowFlow.value,
                    mClearDatabaseFlow.value,
                    mFieldsMappingFlow.value,
                    mDatabase
                )
                mAccountsMappingFlow.emit(accounts)
            }
        }
    }

    private fun startImport() {
        mJob = Job()
        CoroutineScope(Dispatchers.IO + mJob!!).launch {
            mInputStream!!.reset()
            val importer = CsvDataImporter()
            mDatabase.runInTransaction {
                importer.importAccounts(mDatabase, mAccountsMappingFlow.value, mJob!!)
                CsvDataImporter().importData(mDatabase, mInputStream!!, mJob!!)
            }
            mJob?.cancel()
            mJob = null
            setStage(CsvImportState.Finish)
        }
    }
}
