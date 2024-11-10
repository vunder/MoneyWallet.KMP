package ru.alexeystarchikov.moneywallet.reports.models

import com.benasher44.uuid.Uuid
import java.util.*

class AccountChartItem(id: Uuid, name: String) : ChartItem(id, Title = name) {
    val data = ArrayList<ChartItem>()
}
