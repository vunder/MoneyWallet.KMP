package ru.alexeystarchikov.moneywallet.Reports.widget.renders

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import java.math.BigDecimal
import java.math.MathContext

class NetWorthReportRender : LineChartRenderInterface, BarChartRenderInterface {
    override fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth.toFloat() / chartItems.size
        var maxValue = chartItems[0].Value
        var minValue = chartItems[0].Value
        for (i in 1 until chartItems.size) {
            maxValue = maxValue.max(chartItems[i].Value)
            minValue = minValue.min(chartItems[i].Value)
        }
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        val strokePaint = Paint()
        strokePaint.color = Color.RED
        strokePaint.style = Paint.Style.FILL_AND_STROKE
        strokePaint.strokeWidth = 7f
        for (i in 0 until chartItems.size - 1) {
            val left = i * barWidth
            val right = (i + 1) * barWidth
            val y1 = maxValue.subtract(chartItems[i].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
            val y2 = maxValue.subtract(chartItems[i + 1].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
            canvas.drawLine(left, y1, right, y2, strokePaint)
        }
    }

    override fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth / chartItems.size
        var maxValue = chartItems[0].Value
        var minValue = chartItems[0].Value
        for (i in 1 until chartItems.size) {
            maxValue = maxValue.max(chartItems[i].Value)
            minValue = minValue.min(chartItems[i].Value)
        }
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        val fillPaint = Paint()
        fillPaint.color = Color.RED
        fillPaint.alpha = 150
        fillPaint.style = Paint.Style.FILL
        val strokePaint = Paint()
        strokePaint.color = Color.RED
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1f
        val baseLine = maxValue.abs().divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
        for (i in chartItems.indices) {
            val left = i * barWidth
            val right = (i + 1) * barWidth - 1
            val y = maxValue.subtract(chartItems[i].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
            val isPositive = chartItems[i].Value >= BigDecimal.ZERO
            canvas.drawRect(
                    left.toFloat(),
                    if (isPositive) y else baseLine,
                    right.toFloat(),
                    if (isPositive) baseLine else y,
                    fillPaint
            )
            canvas.drawRect(
                    left.toFloat(),
                    if (isPositive) y else baseLine,
                    right.toFloat(),
                    if (isPositive) baseLine else y,
                    strokePaint
            )
        }
    }
}
