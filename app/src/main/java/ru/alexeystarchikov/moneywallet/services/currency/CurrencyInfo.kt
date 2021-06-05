package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrencyInfo(
    @SerialName("id")
    var code: String = "",
    @SerialName("currencyName")
    var name: String = "",
    @SerialName("currencySymbol")
    var suffix: String = ""
)
