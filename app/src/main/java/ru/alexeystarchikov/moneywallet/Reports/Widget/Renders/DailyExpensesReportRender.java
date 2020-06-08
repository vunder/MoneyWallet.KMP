package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class DailyExpensesReportRender implements LineChartRenderInterface, BarChartRenderInterface {
    @Override
    public void renderLineChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        float barWidth = (float) imageWidth / chartItems.size();

        BigDecimal maxValue = chartItems.get(0).Value;
        for (int i = 1; i < chartItems.size(); ++i) {
            maxValue = maxValue.max(chartItems.get(i).Value);
        }
        Paint strokePaint = new Paint();
        strokePaint.setColor(Color.RED);
        strokePaint.setStyle(Paint.Style.FILL_AND_STROKE);
        strokePaint.setStrokeWidth(5);
        for (int i = 0; i < chartItems.size() - 1; ++i) {
            float l = i * barWidth;
            float r = (i + 1) * barWidth;
            float y1 = imageHeight - chartItems.get(i).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
            float y2 = imageHeight - chartItems.get(i + 1).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
            canvas.drawLine(l, y1, r, y2, strokePaint);
        }
    }

    @Override
    public void renderBarChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        int barWidth = imageWidth / chartItems.size();

        BigDecimal maxValue = chartItems.get(0).Value;
        for (int i = 1; i < chartItems.size(); ++i) {
            maxValue = maxValue.max(chartItems.get(i).Value);
        }
        Paint fillPaint = new Paint();
        fillPaint.setColor(Color.RED);
        fillPaint.setAlpha(150);
        fillPaint.setStyle(Paint.Style.FILL);
        Paint strokePaint = new Paint();
        strokePaint.setColor(Color.RED);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1);
        for (int i = 0; i < chartItems.size(); ++i) {
            int l = i * barWidth;
            int r = (i + 1) * barWidth;
            canvas.drawRect(l, imageHeight, r, imageHeight - chartItems.get(i).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue(), fillPaint);
            canvas.drawRect(l, imageHeight, r, imageHeight - chartItems.get(i).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue(), strokePaint);
        }
    }
}
