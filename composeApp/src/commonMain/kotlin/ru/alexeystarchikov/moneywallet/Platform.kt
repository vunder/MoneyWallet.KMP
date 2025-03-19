package ru.alexeystarchikov.moneywallet

interface Platform {
    val name: String
    val deviceName: String
    val platform: String
}

expect fun getPlatform(): Platform