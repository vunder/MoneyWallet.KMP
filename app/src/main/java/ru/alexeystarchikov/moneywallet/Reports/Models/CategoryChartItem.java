package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.math.BigDecimal;

public class CategoryChartItem extends ChartItem {

    public CategoryChartItem(int id) {
        this.CategoryId = id;
    }

    public int CategoryId;
    public BigDecimal ValueWithChilds;
}
