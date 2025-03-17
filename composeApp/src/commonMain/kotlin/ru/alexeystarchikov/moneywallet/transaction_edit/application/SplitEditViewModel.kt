package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class SplitEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _cid = savedStateHandle.getStateFlow<Uuid?>("cid", null)
    private val _pid = savedStateHandle.getStateFlow<Uuid?>("pid", null)
    private val _curId = savedStateHandle.getStateFlow<Uuid?>("curId", null)
    private val _amount = savedStateHandle.getStateFlow("a", BigDecimal.ZERO)
    private var autoCorrectAmount = true
    private val _memo = savedStateHandle.getStateFlow("m", "")

    fun setCategoryId(value: Uuid?, isIncome: Boolean? = null) {
        savedStateHandle["cid"] = value
        if (autoCorrectAmount) {
            if (isIncome == true) {
                savedStateHandle["a"] = _amount.value.abs()
            } else if (isIncome == false) {
                savedStateHandle["a"] = _amount.value.abs().negate()
            }
        }
    }

    fun setProjectId(value: Uuid?) = savedStateHandle.set("pid", value)
    fun setCurrencyId(value: Uuid?) = viewModelScope.launch(Dispatchers.IO) {
        savedStateHandle.set("curId", value ?: database.currencyDao.main()?.id)
    }

    fun setAmount(value: BigDecimal) = savedStateHandle.set("a", value)
    fun setMemo(value: String) = savedStateHandle.set("m", value)

    val categoryName = _cid.flatMapLatest { database.categoryDao.getFlow(it) }
        .map { it?.fullName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    fun getCategoryId() = _cid.value

    var isNegative = true
        private set

    val projectName = _pid.map { database.projectDao.get(it)?.fullName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    fun getProjectId() = _pid.value

    private val _currency = _curId.map { if (it != null) database.currencyDao.get(it) else null }
    val currency =
        _currency.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), Currency.UNKNOWN)
    val amount = _amount
    val amountText = combine(_amount, _currency.filterNotNull()) { amount, currency ->
        currency.amountToText(amount)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")
    val memo = _memo

    fun checkAmount(onDone: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        if (_cid.value != null && autoCorrectAmount) {
            val category = database.categoryDao.getFlow(_cid.value).first()
            if (category?.isIncome == false)
                setAmount(_amount.value.abs().negate())
            else if (category?.isIncome == true)
                setAmount(_amount.value.abs())
        }
        onDone()
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                _cid.flatMapLatest { database.categoryDao.getFlow(it) },
                _amount
            ) { category, amount ->
                if (amount.compareTo(BigDecimal.ZERO) == 0)
                    category == null || !category.isIncome
                else
                    amount < BigDecimal.ZERO
            }.collect { isNegative = it }
        }

        viewModelScope.launch(Dispatchers.IO) {
            transactionPreferenceAccessor.autoCorrectAmountFlow.collect {
                autoCorrectAmount = it
            }
        }
    }
}