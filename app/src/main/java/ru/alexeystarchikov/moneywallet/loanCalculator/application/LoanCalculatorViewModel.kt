package ru.alexeystarchikov.moneywallet.loanCalculator.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kizitonwose.calendar.core.nextMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.pow

@HiltViewModel
class LoanCalculatorViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor
) : ViewModel() {
    private var amount = 0.0
    private var percent = 0.0
    private var months = 0

    private val _paymentFlow = MutableStateFlow<BigDecimal?>(null)
    private val _priceFlow = MutableStateFlow<BigDecimal?>(null)
    private val _chartFlow = MutableStateFlow<ImmutableList<LoanData>>(persistentListOf())

    val mainCurrency = database.currencyRepo.mainCurrency
        .onEach { it.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimals) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Currency.UNKNOWN)
    val payment = _paymentFlow.asStateFlow()
    val price = _priceFlow.asStateFlow()
    val chartData = _chartFlow.asStateFlow()

    fun setLoadAmount(value: Double) {
        amount = value
        calculate()
    }

    fun setYearlyPercent(value: Double) {
        percent = value
        calculate()
    }

    fun setMonths(value: Int) {
        months = value
        calculate()
    }

    fun getAmount() = amount
    fun getMonths() = months
    fun getPercent() = percent

    private fun calculate() {
        var payment = 0.0
        var price = 0.0
        val chartData = mutableListOf<LoanData>()
        if (months > 0 && percent > 0) {
            val percentPerMonth = percent / 100.0 / 12.0
            val power = (1 + percentPerMonth).pow(months.toDouble())
            payment = amount * (percentPerMonth + percentPerMonth / (power - 1))
            price = months * payment - amount
            var currentMonth = YearMonth.now()
            var left = amount
            for (i in 0 until months) {
                val balance = (months - i - 1) * payment
                val amount = (i + 1) * payment
                val percent = left * percent / 100.0 / 12.0
                chartData.add(LoanData(i, currentMonth, percent, left, balance, amount))
                currentMonth = currentMonth.nextMonth
                left = left + percent - payment
            }
        }
        viewModelScope.launch {
            _paymentFlow.emit(BigDecimal(payment))
            _priceFlow.emit(BigDecimal(price))
            _chartFlow.emit(chartData.toPersistentList())
        }
    }
}
