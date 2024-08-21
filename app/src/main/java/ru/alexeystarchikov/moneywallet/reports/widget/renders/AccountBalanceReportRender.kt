package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import java.math.BigDecimal
import java.math.MathContext
import java.util.Date

class AccountBalanceReportRender : LineChartRenderInterface {
    override fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = ColorTemplate.JOYFUL_COLORS
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        var minValue = BigDecimal.valueOf(Double.MAX_VALUE)
        var maxValue = BigDecimal.valueOf(Double.MIN_VALUE)
        var minDate: Date? = null
        var maxDate: Date? = null
        for (ci in chartItems) {
            val accountChartItem = ci as AccountChartItem?
            for (i in accountChartItem!!.data.indices) {
                minValue = minValue.min(accountChartItem.data[i].Value)
                maxValue = maxValue.max(accountChartItem.data[i].Value)
                if (minDate == null || accountChartItem.data[i].Date.before(minDate)) minDate = accountChartItem.data[i].Date
                if (maxDate == null || accountChartItem.data[i].Date.after(maxDate)) maxDate = accountChartItem.data[i].Date
            }
        }
        if (minDate == null || maxDate == null) return
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        for (i in chartItems.indices) {
            val strokePaint = Paint()
            strokePaint.color = colors[i % colors.size]
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 7f
            val accountChartItem = chartItems[i] as AccountChartItem?
            val duration = maxDate.time - minDate.time.toFloat()
            for (j in 0 until accountChartItem!!.data.size - 1) {
                val l = (accountChartItem.data[j].Date.time - minDate.time) / duration * imageWidth
                val r = (accountChartItem.data[j + 1].Date.time - minDate.time) / duration * imageWidth
                val y1 = maxValue.subtract(accountChartItem.data[j].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
                val y2 = maxValue.subtract(accountChartItem.data[j + 1].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
                canvas.drawLine(l, y1, r, y2, strokePaint)
            }
        }
    }
}
