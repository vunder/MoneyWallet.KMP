package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.JXMapViewer
import org.jxmapviewer.viewer.WaypointRenderer
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import kotlin.math.max

class MapItemRenderer : WaypointRenderer<MapItem> {
    override fun paintWaypoint(parentGraphics: Graphics2D, map: JXMapViewer, waypoint: MapItem) {
        val graphics = parentGraphics.create()
        try {
            when (waypoint) {
                is MapItem.Cluster -> {
                    val point = map.tileFactory.geoToPixel(waypoint.position, map.zoom)
                    // Cluster label
                    val label = waypoint.count.toString()
                    graphics.font = graphics.font.deriveFont(Font.BOLD, graphics.font.size + 4f)
                    val metrics = graphics.fontMetrics
                    val tw: Int = metrics.stringWidth(label)
                    val th: Int = metrics.ascent
                    graphics.color = Color.black
                    graphics.drawString(
                        label,
                        point.x.toInt() - tw / 2,
                        point.y.toInt() + th / 2 - 1
                    )
                    // Cluster circle
                    val diameter = max(tw, th) + 6
                    graphics.color = Color(255, 0, 0, 102) // 102 == 40% from 255 (alpha=0.6)
                    graphics.fillOval(
                        point.x.toInt() - diameter / 2,
                        point.y.toInt() - diameter / 2,
                        diameter,
                        diameter
                    )
                }

                is MapItem.LocationSelect -> {
                    val point = map.tileFactory.geoToPixel(waypoint.position, map.zoom)
                    graphics.color = Color(255, 0, 0)
                    graphics.fillPolygon(getPolygon(point))
                    //            val ba = ByteArrayInputStream(
                    //            getDrawableResourceBytes(getSystemResourceEnvironment(), Res.drawable.ic_icon)
                    //            )
                    //            ImageIO.read(ba)
                }

                is MapItem.Heat -> {
                    val greenColor = 255 - (waypoint.heat * 255).toInt()
                    val color = Color(255, greenColor, 0, 153)
                    graphics.color = color
                    graphics.fillRect(
                        waypoint.rect.x,
                        waypoint.rect.y,
                        waypoint.rect.width,
                        waypoint.rect.height
                    )
                }
            }
        } finally {
            graphics.dispose()
        }
    }
}