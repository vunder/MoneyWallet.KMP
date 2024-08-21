package ru.alexeystarchikov.moneywallet.reports.models

import java.math.BigDecimal
import java.util.*

class ProjectChartItem(id: UUID) : ChartItem(id), ISecondaryValue {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren
    override val secondaryValueText: String
        get() = valueWithChildrenText

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.ZERO
    var valueWithChildrenText = ""
}
