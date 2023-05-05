package ru.alexeystarchikov.moneywallet.map

data class GeoBounds(
    val southWest: GeoPos,
    val northEast: GeoPos
) {
    constructor(swlat: Double, swlon: Double, nelat: Double, nelon: Double) : this(
        GeoPos(swlat, swlon), GeoPos(nelat, nelon)
    )
}
