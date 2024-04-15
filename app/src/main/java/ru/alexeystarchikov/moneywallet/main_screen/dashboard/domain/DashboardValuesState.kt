package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

@Immutable
data class DashboardValuesState(
    val dailyIncome: History,
    val dailyExpense: History,
    val weeklyIncome: History,
    val weeklyExpense: History,
    val monthlyIncome: History,
    val monthlyExpense: History,
    val yearlyIncome: History,
    val yearlyExpense: History,
    val total: History,
    val currency: Currency,
    val showAnnualValue: Boolean
) {
    companion object {
        val Empty = DashboardValuesState(
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            Currency.UNKNOWN,
            false
        )
    }
}
