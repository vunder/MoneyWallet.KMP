package ru.alexeystarchikov.moneywallet.map.presentation

import java.awt.Point
import java.awt.Polygon
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter
import javax.swing.JToolTip

class MouseMoveAdapter(
    private val tooltip: JToolTip
) : MouseMotionAdapter() {
    var points = emptyList<Pair<Polygon, String>>()
    val topLeft = Point()

    override fun mouseMoved(e: MouseEvent) {
        val p = e.point
        p.translate(topLeft.x, topLeft.y)
        points.find { it.first.contains(p) }?.let {
            p.translate(-topLeft.x, -topLeft.y)
            p.translate(-tooltip.width / 2, -tooltip.height - 5)
            tooltip.tipText = it.second
            tooltip.location = p
            tooltip.isVisible = true
        } ?: run { tooltip.isVisible = false }
    }
}