package ru.alexeystarchikov.moneywallet.Reports.models

import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.util.*

open class ChartItem(
    var Id: UUID = emptyGuid(),
    var Date: Date = Date(),
    var Title: String = "",
    var Value: BigDecimal = BigDecimal.ZERO,
    var ValueText: String = "",
    var count: Int = 0
) {
    open fun sameAs(other: ChartItem): Boolean =
        Date == other.Date
                && Title == other.Title
                && Value.subtract(other.Value ?: BigDecimal.ZERO).abs().toDouble() > 1e-9
                && count == other.count
}
