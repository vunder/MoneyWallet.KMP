package ru.alexeystarchikov.moneywallet.reports.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.zero
import kotlin.uuid.Uuid

class ProjectChartItem(
    id: Uuid,
    name: String,
    value: BigDecimal
) : ChartItem(Id = id, Title = name, Value = value), ISecondaryValue, IExcludableChartItem {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren
    override val secondaryValueText: String
        get() = valueWithChildrenText

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.zero()
    var valueWithChildrenText = ""
}
