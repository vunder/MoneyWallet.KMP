package ru.alexeystarchikov.moneywallet.currencies.extensions

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

internal fun expirationDays(
    days: Int,
    clock: () -> LocalDateTime = ::currentLocalDateTime
): (() -> LocalDateTime) {
    return {
        val now = clock()
        now.date.plus(days, DateTimeUnit.DAY).atTime(now.time)
    }
}
