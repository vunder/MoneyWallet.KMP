package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Stable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

@Stable
open class ChartItem(
    val Id: Uuid = Uuid.new(),
    val Date: LocalDateTime = currentLocalDateTime(),
    var Title: String = "",
    var Value: BigDecimal = BigDecimal.zero(),
    var ValueText: String = "",
    var count: Int = 0
) {
    open fun sameAs(other: ChartItem): Boolean =
        Date == other.Date
                && Title == other.Title
                && Value.subtract(other.Value).abs().toDouble() > 1e-9
                && count == other.count
}
