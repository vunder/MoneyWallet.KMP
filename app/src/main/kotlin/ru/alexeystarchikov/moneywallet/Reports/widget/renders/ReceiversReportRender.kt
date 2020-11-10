package ru.alexeystarchikov.moneywallet.Reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import java.math.BigDecimal
import java.math.MathContext
import java.util.*
import kotlin.math.min

class ReceiversReportRender : PieChartRenderInterface {
    override fun renderPieChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = ArrayList<Int>()
        for (c in ColorTemplate.VORDIPLOM_COLORS) colors.add(c)
        for (c in ColorTemplate.JOYFUL_COLORS) colors.add(c)
        for (c in ColorTemplate.COLORFUL_COLORS) colors.add(c)
        for (c in ColorTemplate.LIBERTY_COLORS) colors.add(c)
        for (c in ColorTemplate.PASTEL_COLORS) colors.add(c)
        colors.add(ColorTemplate.getHoloBlue())
        val imageWidth = canvas.width
        val imageHeight = canvas.height
        var totalSum = BigDecimal.ZERO
        for (i in chartItems.indices) {
            totalSum = totalSum.add(chartItems[i].Value.abs())
        }
        if (totalSum.compareTo(BigDecimal.ZERO) == 0) return
        val fillPaint = Paint()
        fillPaint.style = Paint.Style.FILL
        val strokePaint = Paint()
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1f
        var count = 0
        val diameter = min(imageWidth, imageHeight).toFloat()
        val left = (imageWidth - diameter) / 2f
        val top = (imageHeight - diameter) / 2f
        var total = BigDecimal.ZERO
        var leftValue = BigDecimal.ZERO
        val rect = RectF(left, top, left + diameter, top + diameter)
        for (chartItem in chartItems) {
            if (chartItem.Value.abs().divide(totalSum, MathContext.DECIMAL128).toFloat() <= 0.01f) {
                leftValue = leftValue.add(chartItem.Value.abs())
            } else {
                drawPie(rect, totalSum, total, chartItem.Value.abs(), colors[count++ % colors.size], strokePaint, fillPaint, canvas)
                total = total.add(chartItem.Value.abs())
            }
        }
        if (leftValue.compareTo(BigDecimal.ZERO) != 0) {
            drawPie(rect, totalSum, total, leftValue, colors[count % colors.size], strokePaint, fillPaint, canvas)
        }
    }

    private fun drawPie(rect: RectF, totalSum: BigDecimal, total: BigDecimal, value: BigDecimal, color: Int, strokePaint: Paint, fillPaint: Paint, canvas: Canvas) {
        fillPaint.color = color
        fillPaint.alpha = 220
        strokePaint.color = color
        val startAngle = -90 + total.divide(totalSum, MathContext.DECIMAL128).toFloat() * 360f
        val angle = value.abs().divide(totalSum, MathContext.DECIMAL128).toFloat() * 360f
        canvas.drawArc(rect, startAngle, angle, true, fillPaint)
        canvas.drawArc(rect, startAngle, angle, true, strokePaint)
    }
}
