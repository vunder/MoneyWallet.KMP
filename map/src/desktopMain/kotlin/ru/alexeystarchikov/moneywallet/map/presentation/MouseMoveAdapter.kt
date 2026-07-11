package ru.alexeystarchikov.moneywallet.map.presentation

import java.awt.Point
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter
import org.jxmapviewer.JXMapViewer
import javax.swing.JToolTip
import javax.swing.Popup
import javax.swing.PopupFactory

class MouseMoveAdapter(
    private val map: JXMapViewer
) : MouseMotionAdapter() {
    var points = emptyList<MapMouseItem>()
    val topLeft = Point()
    private val tooltip = JToolTip().apply { component = map }
    private var popup: Popup? = null
    private var shownLabel: String? = null
    private var shownX = Int.MIN_VALUE
    private var shownY = Int.MIN_VALUE

    fun hideTooltip() {
        popup?.hide()
        popup = null
        shownLabel = null
        shownX = Int.MIN_VALUE
        shownY = Int.MIN_VALUE
    }

    override fun mouseMoved(e: MouseEvent) {
        val mapPoint = e.point
        mapPoint.translate(topLeft.x, topLeft.y)
        points.find { it.polygon.contains(mapPoint) }?.let {
            val label = it.label
            tooltip.tipText = label

            val x = e.xOnScreen - tooltip.width / 2
            val y = e.yOnScreen - tooltip.height - 8

            if (shownLabel == label && shownX == x && shownY == y) {
                return
            }

            popup?.hide()
            popup = PopupFactory.getSharedInstance().getPopup(map, tooltip, x, y)
            popup?.show()

            shownLabel = label
            shownX = x
            shownY = y
        } ?: run { hideTooltip() }
    }
}
