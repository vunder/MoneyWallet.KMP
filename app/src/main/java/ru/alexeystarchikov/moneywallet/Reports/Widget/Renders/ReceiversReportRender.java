package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ReceiversReportRender implements PieChartRenderInterface {
    @Override
    public void renderPieChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        ArrayList<Integer> colors = new ArrayList<>();
        for (int c : ColorTemplate.VORDIPLOM_COLORS)
            colors.add(c);
        for (int c : ColorTemplate.JOYFUL_COLORS)
            colors.add(c);
        for (int c : ColorTemplate.COLORFUL_COLORS)
            colors.add(c);
        for (int c : ColorTemplate.LIBERTY_COLORS)
            colors.add(c);
        for (int c : ColorTemplate.PASTEL_COLORS)
            colors.add(c);
        colors.add(ColorTemplate.getHoloBlue());

        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight();

        BigDecimal totalSum = BigDecimal.ZERO;
        for (int i = 0; i < chartItems.size(); ++i) {
            totalSum = totalSum.add(chartItems.get(i).Value.abs());
        }
        if (totalSum.compareTo(BigDecimal.ZERO) == 0)
            return;

        Paint fillPaint = new Paint();
        fillPaint.setStyle(Paint.Style.FILL);
        Paint strokePaint = new Paint();
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1);

        int count = 0;
        float diameter = Math.min(imageWidth, imageHeight);
        float left = (imageWidth - diameter) / 2f;
        float top = (imageHeight - diameter) / 2f;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal leftValue = BigDecimal.ZERO;

        Collections.sort(chartItems, (i1, i2) -> i2.Value.abs().compareTo(i1.Value.abs()));
        RectF rect = new RectF(left, top, left + diameter, top + diameter);
        for (ChartItem chartItem : chartItems) {
            if (chartItem.Value.abs().divide(totalSum, MathContext.DECIMAL128).floatValue() <= 0.01f) {
                leftValue = leftValue.add(chartItem.Value.abs());
            } else {
                drawPie(rect, totalSum, total, chartItem.Value.abs(), colors.get(count++ % colors.size()), strokePaint, fillPaint, canvas);
                total = total.add(chartItem.Value.abs());
            }
        }
        if (leftValue.compareTo(BigDecimal.ZERO) != 0) {
            drawPie(rect, totalSum, total, leftValue, colors.get(count % colors.size()), strokePaint, fillPaint, canvas);
        }
    }

    private void drawPie(RectF rect, BigDecimal totalSum, BigDecimal total, BigDecimal value, int color, Paint strokePaint, Paint fillPaint, Canvas canvas) {
        fillPaint.setColor(color);
        fillPaint.setAlpha(220);
        strokePaint.setColor(color);

        float startAngle = -90 + total.divide(totalSum, MathContext.DECIMAL128).floatValue() * 360f;
        float angle = value.abs().divide(totalSum, MathContext.DECIMAL128).floatValue() * 360f;

        canvas.drawArc(rect, startAngle, angle, true, fillPaint);
        canvas.drawArc(rect, startAngle, angle, true, strokePaint);
    }
}
