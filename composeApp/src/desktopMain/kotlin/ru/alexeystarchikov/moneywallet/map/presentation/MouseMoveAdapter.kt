package ru.alexeystarchikov.moneywallet.map.presentation

import java.awt.Point
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter
import javax.swing.JToolTip

class MouseMoveAdapter(
    private val tooltip: JToolTip
) : MouseMotionAdapter() {
    var points = emptyList<MapMouseItem>()
    val topLeft = Point()

    override fun mouseMoved(e: MouseEvent) {
        val p = e.point
        p.translate(topLeft.x, topLeft.y)
        points.find { it.polygon.contains(p) }?.let {
            p.translate(-topLeft.x, -topLeft.y)
            p.translate(-tooltip.width / 2, -tooltip.height - 5)
            tooltip.tipText = it.label
            tooltip.location = p
            tooltip.isVisible = true
        } ?: run { tooltip.isVisible = false }
    }
}