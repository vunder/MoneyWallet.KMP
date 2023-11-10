package ru.alexeystarchikov.moneywallet.Reports

sealed class Screen(val route: String) {
    data object ReportsListScreen : Screen("reports")
    data object ReportScreen : Screen("report")
    data object ReportSettingsScreen : Screen("report-settings")
    data object ReportTransactionsScreen : Screen("report-transactions")
}
