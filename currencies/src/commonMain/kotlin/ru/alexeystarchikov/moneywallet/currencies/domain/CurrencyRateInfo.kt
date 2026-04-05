package ru.alexeystarchikov.moneywallet.currencies.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

@Serializable
class CurrencyRateInfo(
    var mainCode: String = "",
    var code: String = "",
    var rate: Double = 0.0,
    var updateTime: Long = currentLocalDateTime().toInstant(TimeZone.Companion.currentSystemDefault())
        .toEpochMilliseconds()
)
