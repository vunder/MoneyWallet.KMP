package ru.alexeystarchikov.moneywallet.reports.presentation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
sealed class ReportViewPresenter: Parcelable {
    data object LineChartView : ReportViewPresenter()
    data object BarChartView : ReportViewPresenter()
    data object PieChartView : ReportViewPresenter()
    data object ListItemsView : ReportViewPresenter()
}
