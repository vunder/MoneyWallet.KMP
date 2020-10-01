package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.math.BigDecimal;

public class CategoryChartItem extends ChartItem implements ISecondaryValue {

    public CategoryChartItem(int id) {
        this.Id = id;
    }

    public BigDecimal ValueWithChildren;
    public int countWithChildren;

    @Override
    public BigDecimal getSecondaryValue() {
        return ValueWithChildren;
    }
}
