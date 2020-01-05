package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import androidx.sqlite.db.SupportSQLiteQuery;

import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public interface ReportItemTransaction {
    SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem);
}
