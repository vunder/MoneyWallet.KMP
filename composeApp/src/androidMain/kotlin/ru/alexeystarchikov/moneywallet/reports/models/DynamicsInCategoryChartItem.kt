package ru.alexeystarchikov.moneywallet.reports.models

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class DynamicsInCategoryChartItem(id: Uuid, title: String) : ChartItem(Id = id, Title = title) {
    val months: MutableList<ChartItem> = ArrayList()
}
