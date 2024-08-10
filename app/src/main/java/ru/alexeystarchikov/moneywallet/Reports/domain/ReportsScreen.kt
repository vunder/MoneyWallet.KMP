package ru.alexeystarchikov.moneywallet.Reports.domain

import android.appwidget.AppWidgetManager
import kotlinx.serialization.Serializable

sealed class ReportsScreen {
    @Serializable
    object ReportsListScreen

    @Serializable
    data class ReportScreen(val widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID)

    @Serializable
    object ReportSettingsScreen

    @Serializable
    object ReportTransactionsScreen
}
