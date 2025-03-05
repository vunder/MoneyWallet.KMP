package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrencyInfo(
    @SerialName("isoCode")
    val code: String = "",
    @SerialName("name")
    val name: String = "",
    @SerialName("symbol")
    val suffix: String = ""
)
