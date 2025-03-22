package ru.alexeystarchikov.moneywallet

interface Platform {
    val name: String
    val deviceName: String
    val platform: String

    fun getMonthNames(): List<String>
}

expect fun getPlatform(): Platform