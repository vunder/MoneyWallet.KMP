package ru.alexeystarchikov.moneywallet

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform