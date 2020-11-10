package ru.alexeystarchikov.moneywallet.Reports.Models

import java.util.*

class AccountChartItem(id: Int, name: String) : ChartItem() {
    var Data: MutableList<ChartItem> = ArrayList()

    init {
        Id = id
        Title = name
    }
}
