package ru.alexeystarchikov.moneywallet.map.presentation

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_icon
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jxmapviewer.JXMapViewer
import org.jxmapviewer.viewer.WaypointRenderer
import java.awt.Graphics2D
import java.awt.Polygon
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

class LocationSelectWaypointRenderer : WaypointRenderer<LocationSelectWaypoint> {
    override fun paintWaypoint(g: Graphics2D, map: JXMapViewer, waypoint: LocationSelectWaypoint) {
        val gr = g.create()
        try {
            val point = map.tileFactory.geoToPixel(waypoint.position, map.zoom)
            gr.color = waypoint.color
            gr.fillPolygon(Polygon().apply {
                addPoint(point.x.toInt(), point.y.toInt())
                addPoint(point.x.toInt() + 10, point.y.toInt() - 20)
                addPoint(point.x.toInt() - 10, point.y.toInt() - 20)
            })
//            val ba = ByteArrayInputStream(
//            getDrawableResourceBytes(getSystemResourceEnvironment(), Res.drawable.ic_icon)
//            )
//            ImageIO.read(ba)
        } finally {
            gr.dispose()
        }
    }
}