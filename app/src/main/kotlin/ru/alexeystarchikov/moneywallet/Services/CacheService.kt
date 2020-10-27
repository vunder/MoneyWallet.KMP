package ru.alexeystarchikov.moneywallet.Services

import java.util.*

interface CacheService {
    fun <T> get() : T
    fun <T> set(value: T, expirationDate: Date? = null)
}
