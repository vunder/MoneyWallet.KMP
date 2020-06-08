package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Paint;

import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.AccountChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class AccountBalanceReportRender implements LineChartRenderInterface {
    @Override
    public void renderLineChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int[] colors = ColorTemplate.JOYFUL_COLORS;
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;

        BigDecimal minValue = BigDecimal.valueOf(Double.MAX_VALUE);
        BigDecimal maxValue = BigDecimal.valueOf(Double.MIN_VALUE);
        Date minDate = null;
        Date maxDate = null;
        for (ChartItem ci : chartItems) {
            AccountChartItem accountChartItem = (AccountChartItem) ci;
            for (int i = 0; i < accountChartItem.Data.size(); ++i) {
                minValue = minValue.min(accountChartItem.Data.get(i).Value);
                maxValue = maxValue.max(accountChartItem.Data.get(i).Value);
                if (minDate == null || accountChartItem.Data.get(i).Date.before(minDate))
                    minDate = accountChartItem.Data.get(i).Date;
                if (maxDate == null || accountChartItem.Data.get(i).Date.after(maxDate))
                    maxDate = accountChartItem.Data.get(i).Date;
            }
        }
        if (minDate == null || maxDate == null)
            return;
        BigDecimal diff = maxValue.subtract(minValue);
        if (diff.compareTo(BigDecimal.ZERO) == 0)
            return;

        for (int i = 0; i < chartItems.size(); ++i) {
            Paint strokePaint = new Paint();
            strokePaint.setColor(colors[i % colors.length]);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(5);
            AccountChartItem accountChartItem = (AccountChartItem) chartItems.get(i);
            float duration = maxDate.getTime() - minDate.getTime();
            for (int j = 0; j < accountChartItem.Data.size() - 1; ++j) {
                float l = (accountChartItem.Data.get(j).Date.getTime() - minDate.getTime()) / duration * imageWidth;
                float r = (accountChartItem.Data.get(j + 1).Date.getTime() - minDate.getTime()) / duration * imageWidth;
                float y1 = maxValue.subtract(accountChartItem.Data.get(j).Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
                float y2 = maxValue.subtract(accountChartItem.Data.get(j + 1).Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
                canvas.drawLine(l, y1, r, y2, strokePaint);
            }
        }
    }
}
