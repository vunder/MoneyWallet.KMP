package ru.alexeystarchikov.moneywallet.reports.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails

interface ReportCalculator {
    val defaultDateRange: ReportDateRange

    suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult
    suspend fun getChartItemTransactions(chartItem: ChartItem): Flow<PagingData<TransactionDetails>>
}