package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Views.ProfitAndLossReportViewBarFragment;

public class ProfitAndLossReportRender implements BarChartRenderInterface {
    @Override
    public void renderBarChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight() - 1;
        int barWidth = imageWidth / chartItems.size();

        BigDecimal maxValue = BigDecimal.ZERO;
        BigDecimal minValue = BigDecimal.ZERO;
        for (int i = 0; i < chartItems.size(); ++i) {
            ProfitAndLossChartItem plItem = (ProfitAndLossChartItem) (chartItems.get(i));
            maxValue = maxValue.max(plItem.Value).max(plItem.Profit).max(plItem.Loss);
            minValue = minValue.min(plItem.Value).min(plItem.Profit).min(plItem.Loss);
        }
        BigDecimal diff = maxValue.subtract(minValue);
        if (diff.compareTo(BigDecimal.ZERO) == 0)
            return;

        int baseLine = maxValue.abs().divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue();

        Paint profitFillPaint = new Paint();
        profitFillPaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getPROFIT_COLOR());
        profitFillPaint.setAlpha(150);
        profitFillPaint.setStyle(Paint.Style.FILL);
        Paint profitStrokePaint = new Paint();
        profitStrokePaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getPROFIT_COLOR());
        profitStrokePaint.setStyle(Paint.Style.STROKE);
        profitStrokePaint.setStrokeWidth(1);

        Paint lossFillPaint = new Paint();
        lossFillPaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getLOSS_COLOR());
        lossFillPaint.setAlpha(150);
        lossFillPaint.setStyle(Paint.Style.FILL);
        Paint lossStrokePaint = new Paint();
        lossStrokePaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getLOSS_COLOR());
        lossStrokePaint.setStyle(Paint.Style.STROKE);
        lossStrokePaint.setStrokeWidth(1);

        Paint diffFillPaint = new Paint();
        diffFillPaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getDIFF_COLOR());
        diffFillPaint.setAlpha(150);
        diffFillPaint.setStyle(Paint.Style.FILL);
        Paint diffStrokePaint = new Paint();
        diffStrokePaint.setColor(ProfitAndLossReportViewBarFragment.Companion.getDIFF_COLOR());
        diffStrokePaint.setStyle(Paint.Style.STROKE);
        diffStrokePaint.setStrokeWidth(1);

        Path diffPath = new Path();
        diffPath.moveTo(0, baseLine);
        for (int i = 0; i < chartItems.size(); ++i) {
            ProfitAndLossChartItem plItem = (ProfitAndLossChartItem) (chartItems.get(i));

            int left = i * barWidth;
            int right = (i + 1) * barWidth - 1;

            drawBar(canvas, left, right, plItem.Profit, maxValue, baseLine, profitStrokePaint, profitFillPaint, imageHeight, diff);
            drawBar(canvas, left, right, plItem.Loss, maxValue, baseLine, lossStrokePaint, lossFillPaint, imageHeight, diff);

            float y = maxValue.subtract(plItem.Value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).floatValue();
            diffPath.lineTo(i * barWidth + barWidth / 2f, y);
        }
        diffPath.lineTo(imageWidth - 1, baseLine);
        diffPath.lineTo(0, baseLine);
        diffPath.close();
        canvas.drawPath(diffPath, diffFillPaint);
        canvas.drawPath(diffPath, diffStrokePaint);
    }

    private void drawBar(Canvas canvas, int left, int right, BigDecimal value, BigDecimal maxValue, int baseLine, Paint stroke, Paint fill, int imageHeight, BigDecimal diff) {
        int y = maxValue.subtract(value).divide(diff, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue();
        boolean isPositive = value.compareTo(BigDecimal.ZERO) >= 0;

        canvas.drawRect(
                left,
                isPositive ? y : baseLine,
                right,
                isPositive ? baseLine : y,
                fill
        );
        canvas.drawRect(
                left,
                isPositive ? y : baseLine,
                right,
                isPositive ? baseLine : y,
                stroke
        );
    }
}
