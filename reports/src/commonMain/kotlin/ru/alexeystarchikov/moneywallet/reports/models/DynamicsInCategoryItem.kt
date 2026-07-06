package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

class DynamicsInCategoryItem(
    date: LocalDateTime,
    title: String,
    value: BigDecimal,
    valueText: String,
    override val percentageChangeText: String,
    override val amountChangeText: String,
    override val isPositive: Boolean,
    id: Uuid
) : ChartItem(Date = date, Title = title, Value = value, ValueText = valueText, Id = id),
    IPercentageChange
