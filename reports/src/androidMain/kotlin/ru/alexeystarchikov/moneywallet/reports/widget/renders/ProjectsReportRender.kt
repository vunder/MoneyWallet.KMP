package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProjectChartItem
import ru.alexeystarchikov.moneywallet.reports.presentation.COLORFUL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.JOYFUL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.LIBERTY_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.PASTEL_COLORS
import ru.alexeystarchikov.moneywallet.reports.presentation.VORDIPLOM_COLORS
import kotlin.math.min

class ProjectsReportRender : PieChartRenderInterface {
    override fun renderPieChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val colors = ArrayList<Int>()
        for (c in VORDIPLOM_COLORS) colors.add(c.value.toInt())
        for (c in JOYFUL_COLORS) colors.add(c.value.toInt())
        for (c in COLORFUL_COLORS) colors.add(c.value.toInt())
        for (c in LIBERTY_COLORS) colors.add(c.value.toInt())
        for (c in PASTEL_COLORS) colors.add(c.value.toInt())
        val imageWidth = canvas.width
        val imageHeight = canvas.height
        var sum = BigDecimal.zero()
        for (i in chartItems.indices) {
            sum = sum.add(chartItems[i].Value.abs())
        }
        if (sum.isZero()) return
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
        for (chartItem in chartItems) {
            fillPaint.color = colors[count % colors.size]
            fillPaint.alpha = 150
            strokePaint.color = colors[count % colors.size]
            val projectChartItem = chartItem as ProjectChartItem
            var startAngle = -90 + total.divide(sum).toFloat() * 360f
            var angle = projectChartItem.Value.abs().divide(sum).toFloat() * 360f
            canvas.drawArc(RectF(left, top, left + diameter, top + diameter), startAngle, angle, true, fillPaint)
            canvas.drawArc(RectF(left, top, left + diameter, top + diameter), startAngle, angle, true, strokePaint)
            total = total.add(projectChartItem.Value.abs())
            if (++count > 5) {
                if (count < chartItems.size) {
                    fillPaint.color = colors[count % colors.size]
                    strokePaint.color = colors[count % colors.size]
                    startAngle = -90 + total.divide(sum).toFloat() * 360f
                    angle = sum.subtract(total).divide(sum).toFloat() * 360f
                    canvas.drawArc(RectF(left, top, left + diameter, top + diameter), startAngle, angle, true, fillPaint)
                    canvas.drawArc(RectF(left, top, left + diameter, top + diameter), startAngle, angle, true, strokePaint)
                }
                break
            }
        }
    }
}
