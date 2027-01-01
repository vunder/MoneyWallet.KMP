package ru.alexeystarchikov.moneywallet.main_screen.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface MainRoutes : NavKey {
    // tab: initial tab to open, set by the mwapp://main/{tab} deep link
    @Serializable
    data class Main(val tab: String? = null) : MainRoutes

    @Serializable
    data object Catalogs : MainRoutes

    @Serializable
    data object BackupSignInError : MainRoutes

    @Serializable
    data object QuotaError : MainRoutes

    @Serializable
    data object AppAbout : MainRoutes

    @Serializable
    data object WhatsNew : MainRoutes

    // onlyPlanned: completed transactions are hidden by the filter at first
    @Serializable
    data class Calendar(val onlyPlanned: Boolean = false) : MainRoutes

    @Serializable
    data object MapView : MainRoutes

    @Serializable
    data class ScheduleHistory(val scheduleId: String) : MainRoutes
}
