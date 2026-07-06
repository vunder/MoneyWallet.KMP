package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.zero
import kotlin.uuid.Uuid

class CategoryChartItem(
    id: Uuid,
    title: String,
    value: BigDecimal
) : ChartItem(Id = id, Title = title, Value = value), ISecondaryValue, IExcludableChartItem {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren
    override val secondaryValueText: String
        get() = valueWithChildrenText

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.zero()
    var valueWithChildrenText = ""

    override fun sameAs(other: ChartItem): Boolean {
        other as CategoryChartItem?
        return super.sameAs(other)
                && countWithChildren == other.countWithChildren
                && valueWithChildren.subtract(other.valueWithChildren).abs().toDouble() > 1e-9
    }
}
