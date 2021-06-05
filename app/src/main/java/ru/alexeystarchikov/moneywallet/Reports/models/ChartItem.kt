package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal
import java.util.*

open class ChartItem(
    var Id: Int = 0,
    var Date: Date = Date(),
    var Title: String = "",
    var Value: BigDecimal = BigDecimal.ZERO,
    var ValueText: String = "",
    var count: Int = 0
)
