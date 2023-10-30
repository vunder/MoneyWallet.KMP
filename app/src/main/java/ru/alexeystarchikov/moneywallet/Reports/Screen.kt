package ru.alexeystarchikov.moneywallet.Reports

sealed class Screen(val route: String) {
    data object ReportsListScreen : Screen("reports")
    data object ReportScreen : Screen("report")
    data object ReportSettingsScreen : Screen("report-settings")
    data object ReportTransactionsScreen : Screen("report-transactions")

    fun withArgs(className: String, name: String, configName: String? = null): String {
        return buildString {
            append(route)
            append("/$className")
            append("/$name")
            if (!configName.isNullOrBlank())
                append("?config=$configName")
        }
    }
}
