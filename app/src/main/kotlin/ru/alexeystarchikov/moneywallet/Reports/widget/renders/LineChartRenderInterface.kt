package ru.alexeystarchikov.moneywallet.Reports.widget.renders

import android.graphics.Canvas
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem

interface LineChartRenderInterface {
    fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas)
}
