package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import ru.alexeystarchikov.moneywallet.helpers.max
import ru.alexeystarchikov.moneywallet.helpers.min
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.presentation.JOYFUL_COLORS

class AccountBalanceReportRender : LineChartRenderInterface {
    override fun renderLineChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = JOYFUL_COLORS
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        var minValue = BigDecimal.fromDouble(Double.MAX_VALUE)
        var maxValue = BigDecimal.fromDouble(Double.MIN_VALUE)
        var minDate: LocalDateTime? = null
        var maxDate: LocalDateTime? = null
        for (ci in chartItems) {
            val accountChartItem = ci as AccountChartItem?
            for (i in accountChartItem!!.data.indices) {
                minValue = minValue.min(accountChartItem.data[i].Value)
                maxValue = maxValue.max(accountChartItem.data[i].Value)
                if (minDate == null || accountChartItem.data[i].Date < minDate) minDate = accountChartItem.data[i].Date
                if (maxDate == null || accountChartItem.data[i].Date > maxDate) maxDate = accountChartItem.data[i].Date
            }
        }
        if (minDate == null || maxDate == null) return
        val diff = maxValue.subtract(minValue)
        if (diff.compareTo(BigDecimal.ZERO) == 0) return
        for (i in chartItems.indices) {
            val strokePaint = Paint()
            strokePaint.color = colors[i % colors.size].value.toInt()
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 7f
            val accountChartItem = chartItems[i] as AccountChartItem?
            val duration = minDate.date.daysUntil(maxDate.date).toFloat()
            for (j in 0 until accountChartItem!!.data.size - 1) {
                val l = minDate.date.daysUntil (accountChartItem.data[j].Date.date) / duration * imageWidth
                val r = minDate.date.daysUntil(accountChartItem.data[j + 1].Date.date) / duration * imageWidth
                val y1 = maxValue.subtract(accountChartItem.data[j].Value).divide(diff)
                    .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
                val y2 = maxValue.subtract(accountChartItem.data[j + 1].Value).divide(diff)
                    .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
                canvas.drawLine(l, y1, r, y2, strokePaint)
            }
        }
    }
}
