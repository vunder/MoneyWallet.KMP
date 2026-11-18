package ru.alexeystarchikov.moneywallet.currencies.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CurrencyRoutes : NavKey {
    @Serializable
    data object Root : CurrencyRoutes

    @Serializable
    data object List : CurrencyRoutes

    @Serializable
    data class Details(val currencyId: String) : CurrencyRoutes
}
