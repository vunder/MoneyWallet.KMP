package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.location.Location
import android.location.LocationManager
import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

@Parcelize
sealed interface LocationData : Parcelable {
    @Parcelize
    data object NoLocation : LocationData

    @Parcelize
    data class Value(
        val lat: Double,
        val lon: Double,
        val alt: Double? = null,
        val acc: Double,
        val altAcc: Double? = null,
        val source: String? = null
    ) : LocationData

    @Parcelize
    data class ManualValue(val lat: Double, val lon: Double) : LocationData

    @Parcelize
    data object Removed : LocationData

    companion object {
        fun from(location: Location) = Value(
            lat = location.latitude,
            lon = location.longitude,
            alt = if (location.hasAltitude()) location.altitude else null,
            acc = location.accuracy.toDouble(),
            altAcc = if (location.hasVerticalAccuracy())
                location.verticalAccuracyMeters.toDouble()
            else
                null,
            source = when (location.provider) {
                LocationManager.GPS_PROVIDER -> LocationSourceEnum.Satellite.toString()
                LocationManager.NETWORK_PROVIDER -> LocationSourceEnum.Cellular.toString()
                "fused" -> LocationSourceEnum.Unknown.toString()
                else -> LocationSourceEnum.Unknown.toString()
            }
        )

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