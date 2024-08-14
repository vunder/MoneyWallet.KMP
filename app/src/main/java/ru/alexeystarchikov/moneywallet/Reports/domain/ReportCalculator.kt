package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem

interface ReportCalculator {
    fun calculate(progress: (Int) -> Unit): List<ChartItem>
}