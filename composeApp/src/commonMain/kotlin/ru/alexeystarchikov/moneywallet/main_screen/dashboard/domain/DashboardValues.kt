package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal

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
    val total: BigDecimal,
    /**
     * Defines if the values are "new": reading first time after app startup or after data reset
     * (e.g. after database restore)
     * "New" values are not animating
     */
    val isNew: Boolean
)
