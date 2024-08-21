package ru.alexeystarchikov.moneywallet.reports.models

import java.util.*

class AccountChartItem(id: UUID, name: String) : ChartItem(id, Title = name) {
    var data = ArrayList<ChartItem>()
}
