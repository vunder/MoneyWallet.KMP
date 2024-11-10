package ru.alexeystarchikov.moneywallet.reports.models

import com.benasher44.uuid.Uuid
import java.math.BigDecimal

class ProjectChartItem(id: Uuid, name: String) : ChartItem(id, Title = name), ISecondaryValue {
    override val secondaryValue: BigDecimal
        get() = valueWithChildren
    override val secondaryValueText: String
        get() = valueWithChildrenText

    var countWithChildren = 0
    var valueWithChildren: BigDecimal = BigDecimal.ZERO
    var valueWithChildrenText = ""
}
