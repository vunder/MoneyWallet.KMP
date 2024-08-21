package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

interface PieChartRenderInterface {
    fun renderPieChart(chartItems: List<ChartItem>, canvas: Canvas)
}
