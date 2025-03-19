package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.location.Location
import android.location.LocationManager
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum

fun LocationData.Companion.from(location: Location) = LocationData.Value(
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