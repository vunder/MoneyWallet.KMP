package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import kotlin.math.pow

enum class SyncPeriod(val value: Int) {
    HalfHour(-1), Hour(0), TwoHours(1), FourHours(2), EightHours(3);

    fun toHours(): Double = 2.0.pow(value)
}
