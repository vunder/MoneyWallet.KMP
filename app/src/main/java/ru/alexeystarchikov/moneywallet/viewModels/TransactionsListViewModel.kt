package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import javax.inject.Inject

@HiltViewModel
class TransactionsListViewModel @Inject constructor() : ViewModel() {
    private val _filterFlow = MutableStateFlow(TransactionFilterModeEnum.None)
    fun setFilter(value: TransactionFilterModeEnum) {
        _filterFlow.update { value}
    }

    fun filter() = _filterFlow.asStateFlow()
}
