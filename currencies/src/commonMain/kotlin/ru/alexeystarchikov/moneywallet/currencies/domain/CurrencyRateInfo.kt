package ru.alexeystarchikov.moneywallet.currencies.domain

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.toEpochMilliseconds

@Serializable
class CurrencyRateInfo(
    var mainCode: String = "",
    var code: String = "",
    var rate: Double = 0.0,
    var updateTime: Long = currentLocalDateTime().toEpochMilliseconds()
)
