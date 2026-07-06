package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal

interface ISecondaryValue {
    val secondaryValue: BigDecimal
    val secondaryValueText: String
}
