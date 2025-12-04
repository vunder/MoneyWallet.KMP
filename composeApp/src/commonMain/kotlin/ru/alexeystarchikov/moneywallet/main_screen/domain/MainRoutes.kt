package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface MainRoutes {
    @Serializable
    data object Main : MainRoutes

    @Serializable
    data object Catalogs : MainRoutes

    @Serializable
    data object BackupSignInError : MainRoutes

    @Serializable
    data object QuotaError : MainRoutes

    @Serializable
    data object Projection : MainRoutes

    @Serializable
    data object AppAbout : MainRoutes

    @Serializable
    data object LoanCalculator : MainRoutes

    @Serializable
    data object Calendar : MainRoutes

    @Serializable
    data object MapView : MainRoutes

    @Serializable
    data object Currencies : MainRoutes

    @Serializable
    data class ScheduleHistory(val scheduleId: String) : MainRoutes
}
