package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders

import android.graphics.Canvas
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem

interface LineChartRenderInterface {
    fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas)
}
