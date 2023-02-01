package ru.alexeystarchikov.moneywallet.preferences.CsvImport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.io.InputStream
import javax.inject.Inject

@HiltViewModel
class CsvImportViewModel @Inject constructor(
    mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private var mStage: CsvImportState = CsvImportState.WelcomeAndFileSelect
    private val mHasNextFlow = MutableStateFlow(false)
    private val mHasPrevFlow = MutableStateFlow(false)
    private val mCanDoNextFlow = MutableStateFlow(false)
    private val mCanDoPrevFlow = MutableStateFlow(false)
    private val mStageFlow = MutableStateFlow(CsvImportState.WelcomeAndFileSelect)

    private lateinit var mInputStream: InputStream

    val hasNext = mHasNextFlow.asStateFlow()
    val hasPrev = mHasPrevFlow.asStateFlow()
    val canDoNext = mCanDoNextFlow.asStateFlow()
    val canDoPrev = mCanDoPrevFlow.asStateFlow()
    val stage = mStageFlow.asStateFlow()

    fun init() {
        viewModelScope.launch {
            setStage(CsvImportState.WelcomeAndFileSelect)

            checkIfHasNextOrPref()
            mCanDoNextFlow.emit(false)
            mCanDoPrevFlow.emit(false)
        }
    }

    var inputStream: InputStream
        get() = mInputStream
        set(value) {
            mInputStream = value
            setStage(CsvImportState.FileParameters)
        }

    private fun setStage(value: CsvImportState) {
        mStage = value
        viewModelScope.launch { mStageFlow.emit(mStage) }
    }

    private suspend fun checkIfHasNextOrPref() {
        mHasPrevFlow.emit(mStage.ordinal > 0)
        mHasNextFlow.emit(mStage.ordinal < CsvImportState.values().size - 1)
    }
}
