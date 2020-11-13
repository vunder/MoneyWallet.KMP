package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal

class ProjectChartItem(id: Int) : ChartItem(), ISecondaryValue {
    override var secondaryValue: BigDecimal = BigDecimal.ZERO
    var countWithChildren = 0
    var ValueWithChildren: BigDecimal = BigDecimal.ZERO

    init {
        Id = id
    }
}
