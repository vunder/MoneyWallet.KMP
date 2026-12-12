package ru.alexeystarchikov.moneywallet.reports.domain

data class AvailableViews(
    val lineView: Boolean,
    val barView: Boolean,
    val pieView: Boolean,
    val listView: Boolean,
    val transactionsView: Boolean,
    val defaultView: ReportViewPresenter = ReportViewPresenter.LineChartView
) {
    fun isAvailable(view: ReportViewPresenter): Boolean = when (view) {
        ReportViewPresenter.LineChartView -> lineView
        ReportViewPresenter.BarChartView -> barView
        ReportViewPresenter.PieChartView -> pieView
        ReportViewPresenter.ListItemsView -> listView
    }
}
