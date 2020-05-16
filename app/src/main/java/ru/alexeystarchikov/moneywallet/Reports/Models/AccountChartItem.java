package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.util.ArrayList;
import java.util.List;

public class AccountChartItem extends ChartItem {
    public AccountChartItem(int id, String name) {
        this.Id = id;
        this.Title = name;
    }

    public List<ChartItem> Data = new ArrayList<>();
}
