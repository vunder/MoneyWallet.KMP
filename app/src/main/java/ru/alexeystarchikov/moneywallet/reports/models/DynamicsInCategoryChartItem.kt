package ru.alexeystarchikov.moneywallet.reports.models

import com.benasher44.uuid.Uuid

class DynamicsInCategoryChartItem(id: Uuid, title: String) : ChartItem(Id = id, Title = title) {
    val months: MutableList<ChartItem> = ArrayList()
}
