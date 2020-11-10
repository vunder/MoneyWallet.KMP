package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders

import android.graphics.Canvas
import android.graphics.Paint
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import java.math.BigDecimal
import java.math.MathContext

class TagsReportRender : BarChartRenderInterface {
    override fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = ColorTemplate.COLORFUL_COLORS
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth / chartItems.size
        var maxValue = BigDecimal.ZERO
        var minValue = BigDecimal.ZERO
        for (i in chartItems.indices) {
            maxValue = maxValue.max(chartItems[i].Value)
            minValue = minValue.min(chartItems[i].Value)
        }
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        val baseLine = maxValue.abs().divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
        for (i in chartItems.indices) {
            val fillPaint = Paint()
            fillPaint.color = colors[i % colors.size]
            fillPaint.alpha = 150
            fillPaint.style = Paint.Style.FILL
            val strokePaint = Paint()
            strokePaint.color = colors[i % colors.size]
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 1f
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
