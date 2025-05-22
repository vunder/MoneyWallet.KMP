package ru.alexeystarchikov.moneywallet.map.presentation

import java.awt.Point
import java.awt.Polygon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import kotlin.uuid.Uuid

class MouseClickAdapter(
    private val onClick: (Uuid) -> Unit
) : MouseAdapter() {
    var points = emptyList<Pair<Polygon, Uuid>>()
    val topLeft = Point()

    override fun mouseClicked(e: MouseEvent) {
        val p = e.point
        p.translate(topLeft.x, topLeft.y)
        points.find { it.first.contains(p) }?.let {
            onClick(it.second)
        }
    }
}