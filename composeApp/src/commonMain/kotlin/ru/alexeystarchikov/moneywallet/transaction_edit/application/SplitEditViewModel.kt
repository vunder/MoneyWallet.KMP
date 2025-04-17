package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class SplitEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: IMoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _cid = savedStateHandle.getStateFlow<String?>("cid", null)
    private val _pid = savedStateHandle.getStateFlow<String?>("pid", null)
    private val _curId = savedStateHandle.getStateFlow<String?>("curId", null)
    private val _amount = savedStateHandle.getStateFlow("a", BigDecimal.ZERO.convertToString())
    private var autoCorrectAmount = true
    private val _memo = savedStateHandle.getStateFlow("m", "")

    fun setCategoryId(value: Uuid?, isIncome: Boolean? = null) {
        savedStateHandle["cid"] = value?.asString()
        if (autoCorrectAmount) {
            if (isIncome == true) {
                setAmount(_amount.value.convertToBigDecimal().abs())
            } else if (isIncome == false) {
                setAmount(_amount.value.convertToBigDecimal().abs().negate())
            }
        }
    }

    fun setProjectId(value: Uuid?) = savedStateHandle.set("pid", value?.asString())
    fun setCurrencyId(value: Uuid?) = viewModelScope.launch(Dispatchers.IO) {
        savedStateHandle["curId"] = (value ?: database.currencyDao.main()?.id)?.asString()
    }

    fun setAmount(value: BigDecimal) = savedStateHandle.set("a", value.convertToString())
    fun setMemo(value: String) = savedStateHandle.set("m", value)

    val categoryName = _cid.map { it?.toUUID() }.flatMapLatest { database.categoryDao.getFlow(it) }
        .map { it?.fullName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    fun getCategoryId() = _cid.value?.toUUID()

    var isNegative = true
        private set

    val projectName = _pid.map { it?.toUUID() }.map { database.projectDao.get(it)?.fullName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    fun getProjectId() = _pid.value?.toUUID()

    private val _currency =
        _curId.map { it?.toUUID() }.map { if (it != null) database.currencyDao.get(it) else null }
    val currency =
        _currency.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), Currency.UNKNOWN)
    val amount = _amount.map { it.convertToBigDecimal() }
    val amountText = combine(
        _amount.map { it.convertToBigDecimal() },
        _currency.filterNotNull()
    ) { amount, currency ->
        currency.amountToText(amount)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")
    val memo = _memo

    fun checkAmount(onDone: suspend () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        if (_cid.value != null && autoCorrectAmount) {
            val category = database.categoryDao.getFlow(_cid.value?.toUUID()).first()
            if (category?.isIncome == false)
                setAmount(_amount.value.convertToBigDecimal().abs().negate())
            else if (category?.isIncome == true)
                setAmount(_amount.value.convertToBigDecimal().abs())
        }
        onDone()
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                _cid.map { it?.toUUID() }.flatMapLatest { database.categoryDao.getFlow(it) },
                _amount.map { it.convertToBigDecimal() }
            ) { category, amount ->
                if (amount.compareTo(BigDecimal.ZERO) == 0)
                    category == null || !category.isIncome
                else
                    amount < BigDecimal.ZERO
            }.collect {
                isNegative = it
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            transactionPreferenceAccessor.autoCorrectAmountFlow.collect {
                autoCorrectAmount = it
            }
        }
    }
}