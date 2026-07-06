package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

interface BarChartRenderInterface {
    fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas)
}
