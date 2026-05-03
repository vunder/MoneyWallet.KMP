package ru.alexeystarchikov.moneywallet.loanCalculator.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.pow

class LoanCalculatorViewModel(
    database: IMoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val savedStateHandle: SavedStateHandle,
    private val timeService: TimeService,
    private val platform: Platform
) : ViewModel() {
    private val _paymentFlow = MutableStateFlow<BigDecimal?>(null)
    private val _priceFlow = MutableStateFlow<BigDecimal?>(null)
    private val _chartFlow = MutableStateFlow<ImmutableList<LoanData>>(persistentListOf())
    private val dateFormat = LocalDate.Format {
        monthName(MonthNames(platform.getMonthNames()))
        char(' ')
        year()
    }

    val payment = _paymentFlow.asStateFlow()
    val paymentText = combine(
        _paymentFlow,
        database.currencyRepo.mainCurrency,
        transactionPreferenceAccessor.preserveDecimalsFlow
    ) { amount, currency, preserveDecimals ->
        amount.formatWith(platform, currency, preserveDecimals)
    }
    val price = _priceFlow.asStateFlow()
    val priceText = combine(
        _priceFlow,
        database.currencyRepo.mainCurrency,
        transactionPreferenceAccessor.preserveDecimalsFlow
    ) { amount, currency, preserveDecimals ->
        amount.formatWith(platform, currency, preserveDecimals)
    }
    val chartData = _chartFlow.asStateFlow()

    fun setLoadAmount(value: Int) {
        savedStateHandle["amount"] = value
        calculate()
    }

    fun setYearlyPercent(value: Double) {
        savedStateHandle["percent"] = value
        calculate()
    }

    fun setMonths(value: Int) {
        savedStateHandle["months"] = value
        calculate()
    }

    fun getAmount() = savedStateHandle.get<Int>("amount") ?: 0
    fun getMonths() = savedStateHandle.get<Int>("months") ?: 0
    fun getPercent() = savedStateHandle.get<Double>("percent") ?: 0.0

    private fun calculate() {
        var payment = 0.0
        var price = 0.0
        val chartData = mutableListOf<LoanData>()

        val months = getMonths()
        val percent = getPercent()
        val amount = getAmount().toDouble()

        if (months > 0 && percent > 0) {
            val monthlyRate = percent / 100.0 / 12.0
            val power = (1 + monthlyRate).pow(months)
            payment = amount * (monthlyRate * power) / (power - 1)
            price = months * payment - amount

            val currentDate = timeService.getLocalDate().let { LocalDate(it.year, it.month, 1) }
            var remainingBalance = amount

            for (i in 0 until months) {
                val interest = remainingBalance * monthlyRate
                val principal = payment - interest
                val principalPercentage = if (payment > 0) (principal / payment) * 100 else 0.0
                val interestPercentage = if (payment > 0) (interest / payment) * 100 else 0.0
                val monthDate = currentDate.plus(i, DateTimeUnit.MONTH)

                chartData.add(
                    LoanData(
                        period = i,
                        month = monthDate,
                        monthText = dateFormat.format(monthDate),
                        paymentAmount = payment,
                        principalAmount = principal,
                        interestAmount = interest,
                        principalPercentage = principalPercentage,
                        interestPercentage = interestPercentage,
                        remainingBalance = remainingBalance
                    )
                )
                remainingBalance -= principal
            }
        }

        _paymentFlow.update { BigDecimal.fromDouble(payment) }
        _priceFlow.update { BigDecimal.fromDouble(price) }
        _chartFlow.update { chartData.toImmutableList() }
    }

    init {
        setLoadAmount(1_000_000)
        setMonths(200)
        setYearlyPercent(5.0)
    }
}
