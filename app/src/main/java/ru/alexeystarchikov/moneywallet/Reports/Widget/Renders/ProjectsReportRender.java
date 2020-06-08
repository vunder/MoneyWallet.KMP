package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;

import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ProjectChartItem;

public class ProjectsReportRender implements PieChartRenderInterface {
    @Override
    public void renderPieChart(List<? extends ChartItem> chartItems, Canvas canvas) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP)
            return;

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

        int imageWidth = canvas.getWidth();
        int imageHeight = canvas.getHeight();

        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < chartItems.size(); ++i) {
            sum = sum.add(chartItems.get(i).Value.abs());
        }
        if (sum.compareTo(BigDecimal.ZERO) == 0)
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

        for (ChartItem chartItem : chartItems) {
            fillPaint.setColor(colors.get(count % colors.size()));
            fillPaint.setAlpha(150);
            strokePaint.setColor(colors.get(count % colors.size()));

            ProjectChartItem projectChartItem = (ProjectChartItem) chartItem;
            float startAngle = -90 + total.divide(sum, MathContext.DECIMAL128).floatValue() * 360f;
            float angle = projectChartItem.Value.abs().divide(sum, MathContext.DECIMAL128).floatValue() * 360f;

            canvas.drawArc(left, top, left + diameter, top + diameter, startAngle, angle, true, fillPaint);
            canvas.drawArc(left, top, left + diameter, top + diameter, startAngle, angle, true, strokePaint);

            total = total.add(projectChartItem.Value.abs());
            if (++count > 5) {
                if (count < chartItems.size()) {
                    fillPaint.setColor(colors.get(count % colors.size()));
                    strokePaint.setColor(colors.get(count % colors.size()));

                    startAngle = -90 + total.divide(sum, MathContext.DECIMAL128).floatValue() * 360f;
                    angle = sum.subtract(total).divide(sum, MathContext.DECIMAL128).floatValue() * 360f;

                    canvas.drawArc(left, top, left + diameter, top + diameter, startAngle, angle, true, fillPaint);
                    canvas.drawArc(left, top, left + diameter, top + diameter, startAngle, angle, true, strokePaint);
                }
                break;
            }
        }
    }
}
