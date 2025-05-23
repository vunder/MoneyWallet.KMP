package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.viewer.DefaultWaypoint
import java.awt.Rectangle

data class HeatItem(
    val rect: Rectangle,
    val heat: Int
) : DefaultWaypoint(0.0, 0.0)