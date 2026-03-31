package ru.alexeystarchikov.moneywallet.domain

//import androidx.compose.runtime.Immutable

//@Immutable
data class Location(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Double,
    val verticalAccuracyMeters: Double?,
    val source: String
)
