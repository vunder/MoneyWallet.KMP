package ru.alexeystarchikov.moneywallet.reports.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed class ReportRoutes : NavKey {
    @Serializable
    data object ReportsListScreen : ReportRoutes()

    @Serializable
    data class ReportScreen(
        val reportType: String,
        val configName: String = "",
        val reportTitle: String = ""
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
