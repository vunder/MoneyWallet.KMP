package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.viewer.DefaultWaypoint
import java.awt.Rectangle
import kotlin.uuid.Uuid

sealed class MapItem(
    lat: Double,
    lon: Double,
) : DefaultWaypoint(lat, lon) {
    class LocationSelect(
        val id: Uuid,
        lat: Double,
        lon: Double,
        val label: String
    ) : MapItem(lat, lon)

    class Cluster(
        lat: Double,
        lon: Double,
        val count: Int,
    ) : MapItem(lat, lon)

    class Heat(
        val rect: Rectangle,
        val heat: Double
    ) : MapItem(0.0, 0.0)
}