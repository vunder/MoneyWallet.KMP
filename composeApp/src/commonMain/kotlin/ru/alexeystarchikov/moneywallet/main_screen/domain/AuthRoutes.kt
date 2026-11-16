package ru.alexeystarchikov.moneywallet.main_screen.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AuthRoutes : NavKey {
    @Serializable
    data object EnterPin : AuthRoutes
}
