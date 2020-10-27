package ru.alexeystarchikov.moneywallet.services.currency

import java.util.*

data class CurrencyRateInfo(
    var rate: Double = 0.0,
    var mainCode: String? = null,
    var code: String? = null,
    var updateTime: Date? = null
)
