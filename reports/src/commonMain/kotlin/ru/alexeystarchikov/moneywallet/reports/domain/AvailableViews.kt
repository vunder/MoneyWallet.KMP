package ru.alexeystarchikov.moneywallet.reports.domain

data class AvailableViews(
    val views: Set<ReportViewPresenter>,
    val transactionsView: Boolean,
    val defaultView: ReportViewPresenter = ReportViewPresenter.LineChartView
) {
    /** The view a report opens on: [defaultView] when available, else the first available one. */
    val initialView: ReportViewPresenter
        get() = defaultView.takeIf { it in views }
            ?: ReportViewPresenter.entries.firstOrNull { it in views }
            ?: ReportViewPresenter.LineChartView
}
