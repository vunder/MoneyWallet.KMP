package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.xygraph.AxisModel
import io.github.koalaplot.core.xygraph.TickValues
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.floor
import kotlin.time.times

class LocalDateTimeAxisModel(
    private val min: LocalDateTime,
    private val max: LocalDateTime,
    val minimumMajorTickSpacing: Dp = 50.dp,
) : AxisModel<LocalDateTime> {
    private fun rangeProvider() =
        min.toInstant(TimeZone.currentSystemDefault())..max.toInstant(TimeZone.currentSystemDefault())

    override fun computeTickValues(axisLength: Dp): TickValues<LocalDateTime> {
        val currentRange = rangeProvider()
        val rangeLength = currentRange.endInclusive - currentRange.start
        val numTicks = floor(axisLength / minimumMajorTickSpacing).toInt()
        return object : TickValues<LocalDateTime> {
            override val majorTickValues: List<LocalDateTime> = List(numTicks) {
                val instant = currentRange.start + it.toDouble() / (numTicks - 1) * rangeLength
                instant.toLocalDateTime(TimeZone.currentSystemDefault())
            }

            override val minorTickValues: List<LocalDateTime> = emptyList()
        }
    }

    override fun computeOffset(point: LocalDateTime): Float {
        val currentRange = rangeProvider()
        return ((point.toInstant(TimeZone.currentSystemDefault()) - currentRange.start) / (currentRange.endInclusive - currentRange.start)).toFloat()
    }
}