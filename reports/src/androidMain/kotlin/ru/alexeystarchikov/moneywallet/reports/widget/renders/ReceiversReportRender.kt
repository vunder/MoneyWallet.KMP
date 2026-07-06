package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.presentation.COLORFUL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.JOYFUL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.LIBERTY_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.PASTEL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.VORDIPLOM_COLORS
import kotlin.math.min

class ReceiversReportRender : PieChartRenderInterface {
    override fun renderPieChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = ArrayList<Int>()
        for (c in VORDIPLOM_COLORS) colors.add(c.value.toInt())
        for (c in JOYFUL_COLORS) colors.add(c.value.toInt())
        for (c in COLORFUL_COLORS) colors.add(c.value.toInt())
        for (c in LIBERTY_COLORS) colors.add(c.value.toInt())
        for (c in PASTEL_COLORS) colors.add(c.value.toInt())
        val imageWidth = canvas.width
        val imageHeight = canvas.height
        var totalSum = BigDecimal.zero()
        for (i in chartItems.indices) {
            totalSum = totalSum.add(chartItems[i].Value.abs())
        }
        if (totalSum.isZero()) return
        val fillPaint = Paint()
        fillPaint.style = Paint.Style.FILL
        val strokePaint = Paint()
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1f
        var count = 0
        val diameter = min(imageWidth, imageHeight).toFloat()
        val left = (imageWidth - diameter) / 2f
        val top = (imageHeight - diameter) / 2f
        var total = BigDecimal.zero()
        var leftValue = BigDecimal.zero()
        val rect = RectF(left, top, left + diameter, top + diameter)
        for (chartItem in chartItems) {
            if (chartItem.Value.abs().divide(totalSum).toFloat() <= 0.01f) {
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
        val startAngle = -90 + total.divide(totalSum).toFloat() * 360f
        val angle = value.abs().divide(totalSum).toFloat() * 360f
        canvas.drawArc(rect, startAngle, angle, true, fillPaint)
        canvas.drawArc(rect, startAngle, angle, true, strokePaint)
    }
}
