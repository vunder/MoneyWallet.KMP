package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal
import java.util.*

class CategoryChartItem(id: UUID) : ChartItem(id), ISecondaryValue {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren
    override val secondaryValueText: String
        get() = valueWithChildrenText

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.ZERO
    var valueWithChildrenText = ""

    override fun sameAs(other: ChartItem): Boolean {
        other as CategoryChartItem?
        return super.sameAs(other)
                && countWithChildren == other.countWithChildren
                && valueWithChildren.subtract(other.valueWithChildren).abs().toDouble() > 1e-9
    }
}
