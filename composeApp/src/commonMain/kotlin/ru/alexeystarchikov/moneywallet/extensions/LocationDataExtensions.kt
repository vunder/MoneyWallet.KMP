package ru.alexeystarchikov.moneywallet.extensions

import ru.alexeystarchikov.moneywallet.domain.LocationData
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

fun TransactionLocation.toLocationData() =
    LocationData.Value(
        lat = this.latitude,
        lon = this.longitude,
        alt = this.altitude,
        acc = this.accuracy,
        altAcc = this.altitudeAccuracy,
        source = this.locationSource?.name
    )
