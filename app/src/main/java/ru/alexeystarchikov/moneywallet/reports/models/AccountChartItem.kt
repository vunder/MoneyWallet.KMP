package ru.alexeystarchikov.moneywallet.reports.models

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class AccountChartItem(id: Uuid, name: String) : ChartItem(id, Title = name) {
    val data = ArrayList<ChartItem>()
}
