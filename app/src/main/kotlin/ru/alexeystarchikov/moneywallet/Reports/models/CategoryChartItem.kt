package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal

class CategoryChartItem(id: Int) : ChartItem(), ISecondaryValue {
    override val secondaryValue: BigDecimal
        get() = ValueWithChildren

    var countWithChildren = 0
    var ValueWithChildren: BigDecimal = BigDecimal.ZERO

    init {
        Id = id
    }
}
