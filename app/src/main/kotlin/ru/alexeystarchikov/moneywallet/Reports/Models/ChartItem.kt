package ru.alexeystarchikov.moneywallet.Reports.Models

import java.math.BigDecimal
import java.util.*

open class ChartItem {
    var Id = 0
    var Date: Date = Date()
    var Title: String = ""
    var Value: BigDecimal = BigDecimal.ZERO
    var ValueText: String = ""
    var count = 0
}
