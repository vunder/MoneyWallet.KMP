package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.datetime.LocalDateTime
import java.math.BigDecimal

class ProfitAndLossChartItem(
    title: String,
    date: LocalDateTime,
    value: BigDecimal,
    valueText: String,
    val profit: BigDecimal,
    val profitText: String,
    val loss: BigDecimal,
    val lossText: String
) : ChartItem(Title = title, Date = date, Value = value, ValueText = valueText)
