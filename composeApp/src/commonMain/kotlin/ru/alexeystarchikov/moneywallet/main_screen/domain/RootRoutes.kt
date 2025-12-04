package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface RootRoutes {
    @Serializable
    data object Auth : RootRoutes

    @Serializable
    data object Main : RootRoutes
}
