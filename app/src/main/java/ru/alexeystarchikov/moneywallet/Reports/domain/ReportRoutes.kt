package ru.alexeystarchikov.moneywallet.Reports.domain

import android.appwidget.AppWidgetManager
import kotlinx.serialization.Serializable

@Serializable
sealed class ReportRoutes {
    @Serializable
    data object ReportsListScreen : ReportRoutes()

    @Serializable
    data class ReportScreen(
        val reportType: String = "",
        val configName: String? = null,
        val widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    ) :
        ReportRoutes()

    @Serializable
    data object ReportSettingsScreen : ReportRoutes()

    @Serializable
    data object ReportTransactionsScreen : ReportRoutes()
}
