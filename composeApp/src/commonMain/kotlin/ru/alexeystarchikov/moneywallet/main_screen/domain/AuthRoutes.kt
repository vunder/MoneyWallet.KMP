package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface AuthRoutes {
    @Serializable
    data object EnterPin : AuthRoutes
}
