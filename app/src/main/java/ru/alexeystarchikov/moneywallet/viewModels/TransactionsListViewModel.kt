package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import javax.inject.Inject

class TransactionsListViewModel @Inject internal constructor() : ViewModel() {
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
