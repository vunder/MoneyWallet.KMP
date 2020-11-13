package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem

interface ReportItemTransaction {
    fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery
}
