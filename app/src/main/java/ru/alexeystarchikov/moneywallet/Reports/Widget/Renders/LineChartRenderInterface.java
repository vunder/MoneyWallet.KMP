package ru.alexeystarchikov.moneywallet.Reports.Widget.Renders;

import android.graphics.Canvas;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public interface LineChartRenderInterface {
    void renderLineChart(List<? extends ChartItem> chartItems, Canvas canvas);
}
