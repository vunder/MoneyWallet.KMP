package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.viewer.DefaultWaypoint
import java.awt.Color

class LocationSelectWaypoint(
    var isTemp: Boolean,
    lat: Double,
    lon: Double,
    var visible: Boolean = true
) : DefaultWaypoint(lat, lon) {
    val color: Color
        get() = if (isTemp)
            Color(255, 0, 0, 102) // 102 == 40% from 255 (alpha=0.6)
        else
            Color(255, 0, 0)
}