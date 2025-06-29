package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid

class TagChartItem(
    id: Uuid,
    title: String,
    value: BigDecimal,
    valueText: String
) : ChartItem(Id = id, Title = title, Value = value, ValueText = valueText), IExcludableChartItem