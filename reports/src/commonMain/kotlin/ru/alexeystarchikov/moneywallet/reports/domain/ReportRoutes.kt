package ru.alexeystarchikov.moneywallet.reports.domain

import kotlinx.serialization.Serializable

@Serializable
sealed class ReportRoutes {
    @Serializable
    data object ReportsListScreen : ReportRoutes()

    @Serializable
    data class ReportScreen(
        val reportType: String,
        val configName: String = ""
    ) : ReportRoutes()

    @Serializable
    data class ReportSettingsScreen(
        val reportType: String,
        val configName: String = ""
    ) : ReportRoutes()

    @Serializable
    data class ReportTransactionsScreen(
        val reportType: String,
        val configName: String = "",
        val item: String
    ) : ReportRoutes()
}
