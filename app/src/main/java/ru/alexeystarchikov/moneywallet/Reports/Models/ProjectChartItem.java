package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.math.BigDecimal;

public class ProjectChartItem extends ChartItem implements ISecondaryValue {
    public ProjectChartItem(int id) {
        this.Id = id;
    }

    public BigDecimal ValueWithChildren;
    public int countWithChildren;

    @Override
    public BigDecimal getSecondaryValue() {
        return ValueWithChildren;
    }
}
