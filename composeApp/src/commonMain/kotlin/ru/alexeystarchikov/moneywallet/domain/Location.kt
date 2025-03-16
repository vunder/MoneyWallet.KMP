package ru.alexeystarchikov.moneywallet.domain

data class Location(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Double,
    val verticalAccuracyMeters: Double?,
    val source: String
)
