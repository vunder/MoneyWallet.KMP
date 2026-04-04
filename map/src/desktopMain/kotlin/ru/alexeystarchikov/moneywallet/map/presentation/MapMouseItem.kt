package ru.alexeystarchikov.moneywallet.map.presentation

import java.awt.Polygon
import kotlin.uuid.Uuid

data class MapMouseItem(
    val polygon: Polygon,
    val id: Uuid,
    val label: String
)
