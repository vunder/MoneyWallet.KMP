package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import javax.inject.Inject

@HiltViewModel
class TransactionsListViewModel @Inject constructor() : ViewModel() {
    private val mFilterLiveData = MutableLiveData<TransactionFilterModeEnum>()
    fun setFilter(value: TransactionFilterModeEnum) {
        mFilterLiveData.postValue(value)
    }

    fun filter(): LiveData<TransactionFilterModeEnum> {
        return mFilterLiveData
    }

    init {
        mFilterLiveData.value = TransactionFilterModeEnum.None
    }
}
