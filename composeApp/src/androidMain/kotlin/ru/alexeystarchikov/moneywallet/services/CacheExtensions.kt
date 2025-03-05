package ru.alexeystarchikov.moneywallet.services

import java.util.*

fun expirationDays(days: Int): (() -> Date) {
    return {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, days)
        calendar.time
    }
}
