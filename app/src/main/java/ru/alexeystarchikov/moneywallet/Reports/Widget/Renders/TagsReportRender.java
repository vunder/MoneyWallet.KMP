package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Paint;

import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class TagsReportRender implements BarChartRenderInterface {
    @Override
    public void renderBarChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int[] colors = ColorTemplate.COLORFUL_COLORS;

        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        int barWidth = imageWidth / chartItems.size();

        BigDecimal maxValue = BigDecimal.ZERO;
        BigDecimal minValue = BigDecimal.ZERO;
        for (int i = 0; i < chartItems.size(); ++i) {
            maxValue = maxValue.max(chartItems.get(i).Value);
            minValue = minValue.min(chartItems.get(i).Value);
        }
        BigDecimal diff = maxValue.subtract(minValue);
        if (diff.compareTo(BigDecimal.ZERO) == 0)
            return;

        int baseLine = minValue.abs().divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue();
        for (int i = 0; i < chartItems.size(); ++i) {
            Paint fillPaint = new Paint();
            fillPaint.setColor(colors[i % colors.length]);
            fillPaint.setAlpha(150);
            fillPaint.setStyle(Paint.Style.FILL);
            Paint strokePaint = new Paint();
            strokePaint.setColor(colors[i % colors.length]);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(1);

            int left = i * barWidth;
            int right = (i + 1) * barWidth - 1;
            int y = maxValue.subtract(chartItems.get(i).Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue();
            boolean isPositive = chartItems.get(i).Value.compareTo(BigDecimal.ZERO) >= 0;

            canvas.drawRect(
                    left,
                    isPositive ? y : baseLine,
                    right,
                    isPositive ? baseLine : y,
                    fillPaint
            );
            canvas.drawRect(
                    left,
                    isPositive ? y : baseLine,
                    right,
                    isPositive ? baseLine : y,
                    strokePaint
            );
        }
    }
}
