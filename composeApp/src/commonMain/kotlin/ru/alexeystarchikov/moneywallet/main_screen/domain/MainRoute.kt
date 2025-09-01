package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.serialization.Serializable

interface MainRoute {
    @Serializable
    data object Projection : MainRoute
}