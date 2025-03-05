package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.serialization.Serializable
import java.util.*

@Serializable
class CurrencyRateInfo(
    var mainCode: String = "",
    var code: String = "",
    var rate: Double = 0.0,
    var updateTime: Long = Calendar.getInstance(Locale.getDefault()).time.time
)
