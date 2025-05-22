package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.viewer.DefaultWaypoint
import java.awt.Color

sealed class MapItem(
    lat: Double,
    lon: Double,
) : DefaultWaypoint(lat, lon) {
    class LocationSelect(
        lat: Double,
        lon: Double
    ) : MapItem(lat, lon) {
        val color: Color
            get() = Color(255, 0, 0)
    }

    class Cluster(
        lat: Double,
        lon: Double,
        val count: Int,
    ) : MapItem(lat, lon) {
        val color: Color
            get() = Color(255, 0, 0, 102) // 102 == 40% from 255 (alpha=0.6)
    }
}