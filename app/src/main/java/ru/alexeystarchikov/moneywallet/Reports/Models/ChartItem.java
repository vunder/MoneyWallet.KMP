package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.math.BigDecimal;
import java.util.Date;

public class ChartItem {
    public int Id;
    public Date Date;
    public String Title;
    public BigDecimal Value;
    public String ValueText;
    public boolean hasResult;
}
