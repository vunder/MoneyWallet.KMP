package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.JXMapViewer
import org.jxmapviewer.viewer.WaypointRenderer
import java.awt.Color
import java.awt.GradientPaint
import java.awt.Graphics2D

class HeatItemRenderer(
    private val maxHeat: Int
) : WaypointRenderer<HeatItem> {
    override fun paintWaypoint(parentGraphics: Graphics2D, map: JXMapViewer, waypoint: HeatItem) {
        val graphics = parentGraphics.create()
        try {
            val greenColor = 255 - (waypoint.heat.toFloat() / maxHeat * 255).toInt()
            val color = Color(255, greenColor, 0, 153)
            graphics.color = color
            GradientPaint(0f, 0f, Color.yellow, maxHeat.toFloat(), 0f, Color.red)
            graphics.fillRect(
                waypoint.rect.x,
                waypoint.rect.y,
                waypoint.rect.width,
                waypoint.rect.height
            )
        } finally {
            graphics.dispose()
        }
    }
}