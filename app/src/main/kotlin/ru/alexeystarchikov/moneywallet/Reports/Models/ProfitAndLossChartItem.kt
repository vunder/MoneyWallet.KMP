package ru.alexeystarchikov.moneywallet.Reports.Models

import java.math.BigDecimal

class ProfitAndLossChartItem : ChartItem() {
    var Profit: BigDecimal = BigDecimal.ZERO
    var ProfitText: String = ""
    var Loss: BigDecimal = BigDecimal.ZERO
    var LossText: String = ""
}
