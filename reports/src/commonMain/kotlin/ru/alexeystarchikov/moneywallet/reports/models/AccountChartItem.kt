package ru.alexeystarchikov.moneywallet.reports.models

import kotlin.uuid.Uuid

class AccountChartItem(id: Uuid, name: String) : ChartItem(id, Title = name) {
    val data = ArrayList<AccountItem>()
}
