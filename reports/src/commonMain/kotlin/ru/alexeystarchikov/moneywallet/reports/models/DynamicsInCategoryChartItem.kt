package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Stable
import kotlin.uuid.Uuid

@Stable
class DynamicsInCategoryChartItem(id: Uuid, title: String) : ChartItem(Id = id, Title = title) {
    val months: MutableList<DynamicsInCategoryItem> = ArrayList()
}
