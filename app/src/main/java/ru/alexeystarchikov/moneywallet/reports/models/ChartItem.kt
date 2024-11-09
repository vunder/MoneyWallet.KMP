package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.UUID

@Stable
open class ChartItem(
    var Id: UUID = emptyGuid(),
    var Date: LocalDateTime = currentLocalDateTime(),
    var Title: String = "",
    var Value: BigDecimal = BigDecimal.ZERO,
    var ValueText: String = "",
    var count: Int = 0
) {
    open fun sameAs(other: ChartItem): Boolean =
        Date == other.Date
                && Title == other.Title
                && Value.subtract(other.Value).abs().toDouble() > 1e-9
                && count == other.count
}
