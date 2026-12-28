package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid

class ReceiverChartItem(
    id: Uuid,
    title: String,
    value: BigDecimal,
    valueText: String,
    override val secondaryValue: BigDecimal,
    override val secondaryValueText: String
) : ChartItem(Id = id, Title = title, Value = value, ValueText = valueText), ISecondaryValue
