package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.max
import ru.alexeystarchikov.moneywallet.extensions.min
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.presentation.COLORFUL_COLORS

class TagsReportRender : BarChartRenderInterface {
    override fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = COLORFUL_COLORS
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth / chartItems.size
        var maxValue = BigDecimal.zero()
        var minValue = BigDecimal.zero()
        for (i in chartItems.indices) {
            maxValue = maxValue.max(chartItems[i].Value)
            minValue = minValue.min(chartItems[i].Value)
        }
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        val baseLine =
            maxValue.abs().divide(diff).multiply(BigDecimal.fromInt(imageHeight)).toFloat()
        for (i in chartItems.indices) {
            val fillPaint = Paint()
            fillPaint.color = colors[i % colors.size].value.toInt()
            fillPaint.alpha = 150
            fillPaint.style = Paint.Style.FILL
            val strokePaint = Paint()
            strokePaint.color = colors[i % colors.size].value.toInt()
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 1f
            val left = i * barWidth
            val right = (i + 1) * barWidth - 1
            val y = maxValue.subtract(chartItems[i].Value).divide(diff)
                .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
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
