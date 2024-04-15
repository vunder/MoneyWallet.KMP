package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

@Immutable
data class DashboardValues(
    val dailyIncome: BigDecimal,
    val dailyExpense: BigDecimal,
    val weeklyIncome: BigDecimal,
    val weeklyExpense: BigDecimal,
    val monthlyIncome: BigDecimal,
    val monthlyExpense: BigDecimal,
    val yearlyIncome: BigDecimal,
    val yearlyExpense: BigDecimal,
    val total: BigDecimal
)
