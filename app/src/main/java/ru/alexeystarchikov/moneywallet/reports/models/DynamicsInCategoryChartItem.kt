package ru.alexeystarchikov.moneywallet.reports.models

import java.util.*

class DynamicsInCategoryChartItem : ChartItem() {
    val months: MutableList<ChartItem> = ArrayList()
}
