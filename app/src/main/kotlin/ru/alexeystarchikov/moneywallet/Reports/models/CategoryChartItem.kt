package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal

class CategoryChartItem(id: Int) : ChartItem(id), ISecondaryValue {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.ZERO
}
