package ru.alexeystarchikov.moneywallet.reports.models

import kotlin.uuid.Uuid

class DynamicsInCategoryChartItem(id: Uuid, title: String) : ChartItem(Id = id, Title = title) {
    val months: MutableList<DynamicsInCategoryItem> = ArrayList()
}
