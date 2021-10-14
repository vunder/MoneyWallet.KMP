package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal
import java.util.*

class ProfitAndLossChartItem : ChartItem(Id = UUID.randomUUID()) {
    var profit: BigDecimal = BigDecimal.ZERO
    var profitText: String = ""
    var loss: BigDecimal = BigDecimal.ZERO
    var lossText: String = ""
}
