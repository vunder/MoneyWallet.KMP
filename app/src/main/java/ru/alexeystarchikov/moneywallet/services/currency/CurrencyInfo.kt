package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrencyInfo(
    @SerialName("isoCode")
    var code: String = "",
    @SerialName("name")
    var name: String = "",
    @SerialName("symbol")
    var suffix: String = ""
)
