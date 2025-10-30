package ru.alexeystarchikov.moneywallet.services

import com.kizitonwose.calendar.core.plusDays
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

fun expirationDays(days: Int): (() -> LocalDateTime) {
    return {
        val now = currentLocalDateTime()
        now.date.plusDays(days).atTime(now.time)
    }
}
