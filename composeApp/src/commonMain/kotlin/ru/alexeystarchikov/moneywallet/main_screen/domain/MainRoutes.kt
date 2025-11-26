package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface MainRoutes {
    @Serializable
    data object BackupSignInError : MainRoutes

    @Serializable
    data object QuotaError : MainRoutes

    @Serializable
    data object Projection : MainRoutes

    @Serializable
    data object AppAbout : MainRoutes
}
