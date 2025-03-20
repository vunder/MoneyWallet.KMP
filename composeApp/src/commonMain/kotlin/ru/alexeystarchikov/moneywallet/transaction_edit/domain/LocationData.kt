package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.models.TransactionLocation

sealed interface LocationData {
    data object NoLocation : LocationData

    data class Value(
        val lat: Double,
        val lon: Double,
        val alt: Double? = null,
        val acc: Double,
        val altAcc: Double? = null,
        val source: String? = null
    ) : LocationData

    data class ManualValue(val lat: Double, val lon: Double) : LocationData

    data object Removed : LocationData

    companion object {
        fun from(location: ru.alexeystarchikov.moneywallet.domain.Location) = Value(
            lat = location.latitude,
            lon = location.longitude,
            alt = location.altitude,
            acc = location.accuracy,
            altAcc = location.verticalAccuracyMeters,
            source = location.source
        )

        fun from(location: TransactionLocation) = Value(
            lat = location.latitude,
            lon = location.longitude,
            alt = location.altitude,
            acc = location.accuracy,
            altAcc = location.altitudeAccuracy,
            source = location.locationSource?.name
        )
    }
}

fun LocationData.convert(): String =
    when (this) {
        is LocationData.NoLocation -> "NoLocation"
        is LocationData.Value -> "Value|$lat|$lon|${alt ?: ""}|$acc|${altAcc ?: ""}|${source ?: ""}"
        is LocationData.ManualValue -> "ManualValue|$lat|$lon"
        is LocationData.Removed -> "Removed"
    }

fun String.toLocationData(): LocationData =
    if (this == "NoLocation")
        LocationData.NoLocation
    else if (this.startsWith("Value|"))
        this.split('|').let {
            LocationData.Value(
                it[1].toDouble(),
                it[2].toDouble(),
                if (it[3].isEmpty()) null else it[3].toDouble(),
                it[4].toDouble(),
                if (it[5].isEmpty()) null else it[5].toDouble(),
                it[6]
            )
        }
    else if (this.startsWith("ManualValue|"))
        this.split('|').let {
            LocationData.ManualValue(it[1].toDouble(), it[2].toDouble())
        }
    else if (this == "Removed")
        LocationData.Removed
    else
        LocationData.NoLocation