package ru.alexeystarchikov.moneywallet.reports.domain

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.models.Currency

interface CustomListViewReportPresenter {
    @Composable
    fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: PersistentList<ChartItem>,
        reportCurrency: Currency,
        onItemClick: (ChartItem) -> Unit
    )
}
