package ru.alexeystarchikov.moneywallet.reports.domain

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

interface CustomListViewReportPresenter {
    @Composable
    fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: ImmutableList<ChartItem>,
        reportCurrency: Currency,
        onItemClick: (ChartItem) -> Unit
    )
}
