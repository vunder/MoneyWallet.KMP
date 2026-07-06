package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.max
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

class DailyExpensesReportRender : LineChartRenderInterface, BarChartRenderInterface {
    override fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth.toFloat() / chartItems.size
        var maxValue = chartItems[0].Value
        for (i in 1 until chartItems.size) {
            maxValue = maxValue.max(chartItems[i].Value)
        }
        val strokePaint = Paint()
        strokePaint.color = Color.RED
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 7f
        for (i in 0 until chartItems.size - 1) {
            val l = i * barWidth
            val r = (i + 1) * barWidth
            val y1 = imageHeight - chartItems[i].Value.divide(maxValue)
                .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
            val y2 = imageHeight - chartItems[i + 1].Value.divide(maxValue)
                .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
            canvas.drawLine(l, y1, r, y2, strokePaint)
        }
    }

    override fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth / chartItems.size
        var maxValue = chartItems[0].Value
        for (i in 1 until chartItems.size) {
            maxValue = maxValue.max(chartItems[i].Value)
        }
        val fillPaint = Paint()
        fillPaint.color = Color.RED
        fillPaint.alpha = 150
        fillPaint.style = Paint.Style.FILL
        val strokePaint = Paint()
        strokePaint.color = Color.RED
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1f
        for (i in chartItems.indices) {
            val l = i * barWidth
            val r = (i + 1) * barWidth
            canvas.drawRect(
                l.toFloat(),
                imageHeight.toFloat(),
                r.toFloat(),
                imageHeight - chartItems[i].Value.divide(maxValue)
                    .multiply(BigDecimal.fromInt(imageHeight)).toFloat(),
                fillPaint
            )
            canvas.drawRect(
                l.toFloat(),
                imageHeight.toFloat(),
                r.toFloat(),
                imageHeight - chartItems[i].Value.divide(maxValue)
                    .multiply(BigDecimal.fromInt(imageHeight)).toFloat(),
                strokePaint
            )
        }
    }
}
