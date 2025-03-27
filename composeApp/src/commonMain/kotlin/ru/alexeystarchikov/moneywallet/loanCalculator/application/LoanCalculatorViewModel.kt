package ru.alexeystarchikov.moneywallet.loanCalculator.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.pow

class LoanCalculatorViewModel(
    database: MoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val timeService: TimeService
) : ViewModel() {
    private var amount = 0.0
    private var percent = 0.0
    private var months = 0

    private val _paymentFlow = MutableStateFlow<BigDecimal?>(null)
    private val _priceFlow = MutableStateFlow<BigDecimal?>(null)
    private val _chartFlow = MutableStateFlow<ImmutableList<LoanData>>(persistentListOf())

    val mainCurrency = combine(
        database.currencyRepo.mainCurrency,
        transactionPreferenceAccessor.preserveDecimalsFlow
    ) { currency, preserveDecimals ->
        currency.setPreserveDecimals(preserveDecimals)
        currency
    }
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
            val power = (1 + percentPerMonth).pow(months)
            payment = amount * (percentPerMonth + percentPerMonth / (power - 1))
            price = months * payment - amount
            var currentDate = timeService.getLocalDate().let { LocalDate(it.year, it.month, 1) }
            var left = amount
            for (i in 0 until months) {
                val balance = (months - i - 1) * payment
                val amount = (i + 1) * payment
                val percent = left * percent / 100.0 / 12.0
                chartData.add(LoanData(i, currentDate, percent, left, balance, amount))
                currentDate = currentDate.plus(1, DateTimeUnit.MONTH)
                left = left + percent - payment
            }
        }

        _paymentFlow.update { BigDecimal.fromDouble(payment) }
        _priceFlow.update { BigDecimal.fromDouble(price) }
        _chartFlow.update { chartData.toImmutableList() }
    }
}
