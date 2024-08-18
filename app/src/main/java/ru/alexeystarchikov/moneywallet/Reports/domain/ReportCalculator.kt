package ru.alexeystarchikov.moneywallet.Reports.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails

interface ReportCalculator {
    fun calculate(progress: (Int) -> Unit): List<ChartItem>
    fun getChartItemTransactions(chartItem: ChartItem): Flow<PagingData<TransactionDetails>>
}