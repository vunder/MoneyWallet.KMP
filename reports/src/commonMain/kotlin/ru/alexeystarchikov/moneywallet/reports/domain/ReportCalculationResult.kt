package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

data class ReportCalculationResult(
    val items: List<ChartItem> = emptyList(),
    val total: String = ""
) {
    companion object {
        val EMPTY = ReportCalculationResult()
    }
}
