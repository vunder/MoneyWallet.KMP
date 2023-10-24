package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.pow

@HiltViewModel
class LoanCalculatorViewModel @Inject constructor(
    database: MoneyWalletDatabase
) : ViewModel() {
    data class LoanData(
        val Period: Int,
        val Date: Date,
        val Percents: Double,
        val AmountLeft: Double,
        val Balance: Double,
        val Amount: Double
    )

    private var amount = 0.0
    private var percent = 0.0
    private var months = 0

    private val _paymentFlow = MutableStateFlow<BigDecimal?>(null)
    private val _priceFlow = MutableStateFlow<BigDecimal?>(null)
    private val _chartFlow = MutableStateFlow<List<LoanData>>(emptyList())

    val mainCurrency = database.currencyRepo.mainCurrency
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
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.DATE, calendar[Calendar.DAY_OF_MONTH] - 1)
            var left = amount
            for (i in 0 until months) {
                val balance = (months - i - 1) * payment
                val amount = (i + 1) * payment
                val percent = left * percent / 100.0 / 12.0
                chartData.add(LoanData(i, calendar.time, percent, left, balance, amount))
                calendar.add(Calendar.DATE, 1)
                left = left + percent - payment
            }
        }
        viewModelScope.launch {
            _paymentFlow.emit(BigDecimal(payment))
            _priceFlow.emit(BigDecimal(price))
            _chartFlow.emit(chartData)
        }
    }
}
