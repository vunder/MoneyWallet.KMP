package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem

interface ReportItemTransaction {
    fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery
}