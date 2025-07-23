package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

class DailyExpenseChartItem(
    id: Uuid,
    date: LocalDateTime,
    title: String,
    value: BigDecimal,
    valueText: String,
    override val percentageChangeText: String,
    override val amountChangeText: String,
    override val isPositive: Boolean
) : ChartItem(id, date, title, value, valueText), IPercentageChange