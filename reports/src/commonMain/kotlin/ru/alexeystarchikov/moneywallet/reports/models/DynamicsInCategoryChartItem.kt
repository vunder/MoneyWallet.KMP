package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Stable
import kotlin.uuid.Uuid

@Stable
class DynamicsInCategoryChartItem(id: Uuid, title: String) : ChartItem(Id = id, Title = title) {
    val months: MutableList<DynamicsInCategoryItem> = ArrayList()

    /** Running total from the report start to the end of each period, for the line view. */
    val runningTotal = AccountChartItem(id, title)
}
