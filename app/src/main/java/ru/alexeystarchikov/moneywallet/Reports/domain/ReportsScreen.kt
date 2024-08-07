package ru.alexeystarchikov.moneywallet.Reports.domain

sealed class ReportsScreen(val route: String) {
    data object ReportsListScreen : ReportsScreen("reports")
    data object ReportScreen : ReportsScreen("report") {
        val routeTemplate = "$route?widgetId=widgetId"
    }
    data object ReportSettingsScreen : ReportsScreen("report-settings")
    data object ReportTransactionsScreen : ReportsScreen("report-transactions")
}