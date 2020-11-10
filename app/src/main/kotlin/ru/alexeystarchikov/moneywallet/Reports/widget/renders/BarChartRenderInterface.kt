package ru.alexeystarchikov.moneywallet.Reports.widget.renders

import android.graphics.Canvas
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem

interface BarChartRenderInterface {
    fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas)
}
