package ru.alexeystarchikov.moneywallet.Reports.presentation

sealed class ReportViewPresenter {
    data object LineChartView : ReportViewPresenter()
    data object BarChartView : ReportViewPresenter()
    data object PieChartView : ReportViewPresenter()
    data object ListItemsView : ReportViewPresenter()
}
