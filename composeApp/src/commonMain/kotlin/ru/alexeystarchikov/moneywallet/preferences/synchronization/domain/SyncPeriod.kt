package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

enum class SyncPeriod(val value: Int) {
    HalfHour(-1), Hour(0), TwoHours(1), FourHours(2), EightHours(3)
}
