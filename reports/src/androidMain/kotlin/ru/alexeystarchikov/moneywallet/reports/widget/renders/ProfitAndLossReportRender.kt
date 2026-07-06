package ru.alexeystarchikov.moneywallet.reports.widget.renders

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.max
import ru.alexeystarchikov.moneywallet.extensions.min
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem

class ProfitAndLossReportRender : BarChartRenderInterface {
    override fun renderBarChart(chartItems: List<ChartItem>, canvas: Canvas) {
        val imageWidth = canvas.width
        val imageHeight = canvas.height - 1
        val barWidth = imageWidth / chartItems.size
        var maxValue = BigDecimal.zero()
        var minValue = BigDecimal.zero()
        for (i in chartItems.indices) {
            val plItem = chartItems[i] as ProfitAndLossChartItem?
            maxValue = maxValue.max(plItem!!.Value).max(plItem.profit).max(plItem.loss)
            minValue = minValue.min(plItem.Value).min(plItem.profit).min(plItem.loss)
        }
        val diff = maxValue.subtract(minValue)
        if (diff.isZero()) return
        val baseLine = maxValue.abs().divide(diff)
            .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
        val profitFillPaint = Paint()
        profitFillPaint.color = PROFIT_COLOR
        profitFillPaint.alpha = 150
        profitFillPaint.style = Paint.Style.FILL
        val profitStrokePaint = Paint()
        profitStrokePaint.color = PROFIT_COLOR
        profitStrokePaint.style = Paint.Style.STROKE
        profitStrokePaint.strokeWidth = 1f
        val lossFillPaint = Paint()
        lossFillPaint.color = LOSS_COLOR
        lossFillPaint.alpha = 150
        lossFillPaint.style = Paint.Style.FILL
        val lossStrokePaint = Paint()
        lossStrokePaint.color = LOSS_COLOR
        lossStrokePaint.style = Paint.Style.STROKE
        lossStrokePaint.strokeWidth = 1f
        val diffFillPaint = Paint()
        diffFillPaint.color = DIFF_COLOR
        diffFillPaint.alpha = 150
        diffFillPaint.style = Paint.Style.FILL
        val diffStrokePaint = Paint()
        diffStrokePaint.color = DIFF_COLOR
        diffStrokePaint.style = Paint.Style.STROKE
        diffStrokePaint.strokeWidth = 1f
        val diffPath = Path()
        diffPath.moveTo(0f, baseLine)
        for (i in chartItems.indices) {
            val plItem = chartItems[i] as ProfitAndLossChartItem?
            val left = i * barWidth
            val right = (i + 1) * barWidth - 1
            drawBar(
                canvas,
                left,
                right,
                plItem!!.profit,
                maxValue,
                baseLine,
                profitStrokePaint,
                profitFillPaint,
                imageHeight,
                diff
            )
            drawBar(
                canvas,
                left,
                right,
                plItem.loss,
                maxValue,
                baseLine,
                lossStrokePaint,
                lossFillPaint,
                imageHeight,
                diff
            )
            val y = maxValue.subtract(plItem.Value).divide(diff)
                .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
            diffPath.lineTo(i * barWidth + barWidth / 2f, y)
        }
        diffPath.lineTo(imageWidth - 1.toFloat(), baseLine)
        diffPath.lineTo(0f, baseLine)
        diffPath.close()
        canvas.drawPath(diffPath, diffFillPaint)
        canvas.drawPath(diffPath, diffStrokePaint)
    }

    private fun drawBar(
        canvas: Canvas,
        left: Int,
        right: Int,
        value: BigDecimal,
        maxValue: BigDecimal,
        baseLine: Float,
        stroke: Paint,
        fill: Paint,
        imageHeight: Int,
        diff: BigDecimal
    ) {
        val y = maxValue.subtract(value).divide(diff)
            .multiply(BigDecimal.fromInt(imageHeight)).toFloat()
        val isPositive = value >= BigDecimal.ZERO
        canvas.drawRect(
            left.toFloat(),
            if (isPositive) y else baseLine,
            right.toFloat(),
            if (isPositive) baseLine else y,
            fill
        )
        canvas.drawRect(
            left.toFloat(),
            if (isPositive) y else baseLine,
            right.toFloat(),
            if (isPositive) baseLine else y,
            stroke
        )
    }

    companion object {
        val LOSS_COLOR = Color.argb(0xCF, 0xFF, 0, 0)
        val PROFIT_COLOR = Color.argb(0xCF, 0, 0x80, 0)
        const val DIFF_ALPHA = 0xCF
        val DIFF_COLOR = Color.argb(DIFF_ALPHA, 0, 0, 0xFF)
    }
}
