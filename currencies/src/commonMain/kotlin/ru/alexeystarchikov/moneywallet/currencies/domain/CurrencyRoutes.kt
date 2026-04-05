package ru.alexeystarchikov.moneywallet.currencies.domain

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CurrencyRoutes {
    @Serializable
    data object Root : CurrencyRoutes

    @Serializable
    data object List : CurrencyRoutes

    @Serializable
    data class Details(val currencyId: String) : CurrencyRoutes
}
