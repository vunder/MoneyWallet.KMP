package ru.alexeystarchikov.moneywallet.Reports.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails

interface ReportCalculator {
    val defaultDateRange: ReportDateRange

    fun calculate(progress: (Int) -> Unit): List<ChartItem>
    fun getChartItemTransactions(chartItem: ChartItem): Flow<PagingData<TransactionDetails>>
}