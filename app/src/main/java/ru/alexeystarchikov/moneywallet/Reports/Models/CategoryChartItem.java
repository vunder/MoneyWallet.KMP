package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.math.BigDecimal;

public class CategoryChartItem extends ChartItem {

    public CategoryChartItem(int id) {
        this.Id = id;
    }

    public BigDecimal ValueWithChilds;
}
