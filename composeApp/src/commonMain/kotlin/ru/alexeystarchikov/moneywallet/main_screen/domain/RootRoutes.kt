package ru.alexeystarchikov.moneywallet.main_screen.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface RootRoutes : NavKey {
    @Serializable
    data object Auth : RootRoutes

    @Serializable
    data object Main : RootRoutes
}
