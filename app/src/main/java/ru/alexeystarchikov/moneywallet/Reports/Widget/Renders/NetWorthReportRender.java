package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class NetWorthReportRender implements LineChartRenderInterface, BarChartRenderInterface {
    @Override
    public void renderLineChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        float barWidth = (float) imageWidth / chartItems.size();

        BigDecimal maxValue = chartItems.get(0).Value;
        BigDecimal minValue = chartItems.get(0).Value;
        for (int i = 1; i < chartItems.size(); ++i) {
            maxValue = maxValue.max(chartItems.get(i).Value);
            minValue = minValue.min(chartItems.get(i).Value);
        }
        BigDecimal diff = maxValue.subtract(minValue);
        if (diff.compareTo(BigDecimal.ZERO) == 0)
            return;

        Paint strokePaint = new Paint();
        strokePaint.setColor(Color.RED);
        strokePaint.setStyle(Paint.Style.FILL_AND_STROKE);
        strokePaint.setStrokeWidth(3);
        for (int i = 0; i < chartItems.size() - 1; ++i) {
            float left = i * barWidth;
            float right = (i + 1) * barWidth;
            float y1 = maxValue.subtract(chartItems.get(i).Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
            float y2 = maxValue.subtract(chartItems.get(i + 1).Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
            canvas.drawLine(left, y1, right, y2, strokePaint);
        }
    }

    @Override
    public void renderBarChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        int barWidth = imageWidth / chartItems.size();

        BigDecimal maxValue = chartItems.get(0).Value;
        BigDecimal minValue = chartItems.get(0).Value;
        for (int i = 1; i < chartItems.size(); ++i) {
            maxValue = maxValue.max(chartItems.get(i).Value);
            minValue = minValue.min(chartItems.get(i).Value);
        }
        BigDecimal diff = maxValue.subtract(minValue);
        if (diff.compareTo(BigDecimal.ZERO) == 0)
            return;

        Paint fillPaint = new Paint();
        fillPaint.setColor(Color.RED);
        fillPaint.setAlpha(150);
        fillPaint.setStyle(Paint.Style.FILL);
        Paint strokePaint = new Paint();
        strokePaint.setColor(Color.RED);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1);
        int baseLine = minValue.abs().divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue();
        for (int i = 0; i < chartItems.size(); ++i) {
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
