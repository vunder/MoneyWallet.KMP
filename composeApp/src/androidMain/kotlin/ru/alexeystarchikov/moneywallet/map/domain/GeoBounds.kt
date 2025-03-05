package ru.alexeystarchikov.moneywallet.map.domain

data class GeoBounds(
    val southWest: GeoPos,
    val northEast: GeoPos
) {
    constructor(swlat: Double, swlon: Double, nelat: Double, nelon: Double) : this(
        GeoPos(swlat, swlon), GeoPos(nelat, nelon)
    )
}
