package ru.alexeystarchikov.moneywallet.reports.models

import java.math.BigDecimal

interface ISecondaryValue {
    val secondaryValue: BigDecimal
    val secondaryValueText: String
}
