package ru.alexeystarchikov.moneywallet.services.currency

import java.util.*

data class CurrencyRateInfo(
    var mainCode: String = "",
    var code: String = "",
    var rate: Double = 0.0,
    var updateTime: Date = Calendar.getInstance(Locale.getDefault()).time
)
