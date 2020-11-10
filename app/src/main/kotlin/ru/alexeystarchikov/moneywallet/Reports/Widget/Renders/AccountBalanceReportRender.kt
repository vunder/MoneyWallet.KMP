package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders

import android.graphics.Canvas
import android.graphics.Paint
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.Reports.Models.AccountChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import java.math.BigDecimal
import java.math.MathContext
import java.util.*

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
            for (i in accountChartItem!!.Data.indices) {
                minValue = minValue.min(accountChartItem.Data[i].Value)
                maxValue = maxValue.max(accountChartItem.Data[i].Value)
                if (minDate == null || accountChartItem.Data[i].Date.before(minDate)) minDate = accountChartItem.Data[i].Date
                if (maxDate == null || accountChartItem.Data[i].Date.after(maxDate)) maxDate = accountChartItem.Data[i].Date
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
            for (j in 0 until accountChartItem!!.Data.size - 1) {
                val l = (accountChartItem.Data[j].Date.time - minDate.time) / duration * imageWidth
                val r = (accountChartItem.Data[j + 1].Date.time - minDate.time) / duration * imageWidth
                val y1 = maxValue.subtract(accountChartItem.Data[j].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
                val y2 = maxValue.subtract(accountChartItem.Data[j + 1].Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight.toLong())).toFloat()
                canvas.drawLine(l, y1, r, y2, strokePaint)
            }
        }
    }
}
