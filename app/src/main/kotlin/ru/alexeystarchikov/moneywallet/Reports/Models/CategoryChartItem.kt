package ru.alexeystarchikov.moneywallet.Reports.Models

import java.math.BigDecimal

class CategoryChartItem(id: Int) : ChartItem(), ISecondaryValue {
    override var secondaryValue: BigDecimal = BigDecimal.ZERO
    var countWithChildren = 0
    var ValueWithChildren: BigDecimal = BigDecimal.ZERO

    init {
        Id = id
    }
}
