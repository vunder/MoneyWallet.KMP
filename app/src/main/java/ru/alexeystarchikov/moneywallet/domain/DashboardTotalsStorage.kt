package ru.alexeystarchikov.moneywallet.domain

import java.math.BigDecimal

interface DashboardTotalsStorage {
    var dailyIncome: BigDecimal
    var dailyExpense: BigDecimal
    var weeklyIncome: BigDecimal
    var weeklyExpense: BigDecimal
    var monthlyIncome: BigDecimal
    var monthlyExpense: BigDecimal
    var yearlyIncome: BigDecimal
    var yearlyExpense: BigDecimal
    var total: BigDecimal
    fun reset()
}
