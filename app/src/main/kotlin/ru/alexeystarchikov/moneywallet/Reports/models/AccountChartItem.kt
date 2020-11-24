package ru.alexeystarchikov.moneywallet.Reports.models

import java.util.*

class AccountChartItem(id: Int, name: String) : ChartItem(id, Title = name) {
    var Data: MutableList<ChartItem> = ArrayList()
}
