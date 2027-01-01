package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val MinColumnWidth = 320.dp

/** Two columns when both fit into the list itself, whatever the window width is: details may be open next to it */
internal object TwoColumns : GridCells {
    fun Density.hasTwoColumns(availableSize: Int, spacing: Int): Boolean =
        (availableSize - spacing) / 2 >= MinColumnWidth.roundToPx()

    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        if (!hasTwoColumns(availableSize, spacing)) return listOf(availableSize)
        val columnWidth = (availableSize - spacing) / 2
        return listOf(columnWidth, availableSize - spacing - columnWidth)
    }
}
