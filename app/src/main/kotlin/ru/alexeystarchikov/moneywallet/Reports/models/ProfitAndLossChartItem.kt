package ru.alexeystarchikov.moneywallet.Reports.models

import java.math.BigDecimal

class ProfitAndLossChartItem : ChartItem() {
    var profit: BigDecimal = BigDecimal.ZERO
    var profitText: String = ""
    var loss: BigDecimal = BigDecimal.ZERO
    var lossText: String = ""
}
