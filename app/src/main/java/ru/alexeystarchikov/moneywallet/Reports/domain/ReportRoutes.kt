package ru.alexeystarchikov.moneywallet.Reports.domain

import kotlinx.serialization.Serializable

@Serializable
sealed class ReportRoutes {
    @Serializable
    data object ReportsListScreen : ReportRoutes()

    @Serializable
    data class ReportScreen(
        val reportType: ReportClassType,
        val configName: String = ""
    ) : ReportRoutes()

    @Serializable
    data class ReportSettingsScreen(
        val reportType: ReportClassType,
        val configName: String = ""
    ) : ReportRoutes()

    @Serializable
    data class ReportTransactionsScreen(
        val reportType: ReportClassType,
        val configName: String = "",
        val item: String
    ) : ReportRoutes()
}
