package ru.alexeystarchikov.moneywallet.preferences.CsvImport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.io.InputStream
import javax.inject.Inject

@HiltViewModel
class CsvImportViewModel @Inject constructor(
    mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private var mStage: CsvImportState = CsvImportState.WelcomeAndFileSelect
    private val mHasNextFlow = MutableSharedFlow<Boolean>()
    private val mHasPrevFlow = MutableSharedFlow<Boolean>()
    private val mCanDoNextFlow = MutableSharedFlow<Boolean>()
    private val mCanDoPrevFlow = MutableSharedFlow<Boolean>()

    private lateinit var mInputStream: InputStream

    val hasNext = mHasNextFlow.asSharedFlow()
    val hasPrev = mHasPrevFlow.asSharedFlow()
    val canDoNext = mCanDoNextFlow.asSharedFlow()
    val canDoPrev = mCanDoPrevFlow.asSharedFlow()

    fun init() {
        viewModelScope.launch {
            mStage = CsvImportState.WelcomeAndFileSelect

            checkIfHasNextOrPref()
            mCanDoNextFlow.emit(false)
            mCanDoPrevFlow.emit(false)
        }
    }

    var inputStream: InputStream
        get() = mInputStream
        set(value) {
            mInputStream = value
        }

    private suspend fun checkIfHasNextOrPref() {
        mHasPrevFlow.emit(mStage > CsvImportState.values()[0])
        mHasPrevFlow.emit(mStage < CsvImportState.values()[CsvImportState.values().size - 1])
    }
}
