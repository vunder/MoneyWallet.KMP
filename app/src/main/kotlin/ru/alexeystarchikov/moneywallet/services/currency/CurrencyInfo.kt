package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.serialization.Serializable

@Serializable
data class CurrencyInfo(
    var code: String = "",
    var name: String = "",
    var suffix: String = ""
)
