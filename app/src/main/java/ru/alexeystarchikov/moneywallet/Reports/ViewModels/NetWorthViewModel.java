package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

import static ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency.*;

public class NetWorthViewModel extends CustomReportViewModel {

    @Inject
    public NetWorthViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        Date[] dates = new Date[2];
        if (!mConfiguration.isAllTheTime()) {
            mConfiguration.getDateRange(dates);
        }
        StringBuilder conditions = new StringBuilder();
        applyAccountsFilter(conditions);
        applyReceiversFilter(conditions);
        boolean hasCategories = applyCategoriesFilter(conditions);
        boolean hasProjects = applyProjectsFilter(conditions);
        applyConfirmationFilter(conditions);

        StringBuilder transactionsConditions = new StringBuilder(conditions);
        StringBuilder splitsConditions = new StringBuilder();
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n");
        }
        String currencyStatement = SQLQueryHelper.getCurrencyRateStatement();

        String sqlSplits = "SELECT total(\"Transaction\".Amount * " +
                "(" + SQLQueryHelper.getCurrencyRateStatement() + "))" +
                " FROM \"Transaction\"" +
                " JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID" +
                " WHERE";
        //Getting initial value
        Cursor cursor = mDatabase.getOpenHelper().getReadableDatabase().query(String.format(
                "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date<?) %s",
                currencyStatement,
                transactionsConditions), new Object[] { DateTypeConverter.toString(dates[0]) });
        BigDecimal sum = BigDecimal.ZERO;
        if (cursor.moveToNext()) {
            sum = BigDecimal.valueOf(cursor.getDouble(0));
        }
        cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlSplits + " Date<?", new Object[] { DateTypeConverter.toString(dates[0]) });
        if (cursor.moveToNext()) {
            sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
        }
        List<ChartItem> items = new ArrayList<>();
        double total = dates[1].getTime() - dates[0].getTime();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(dates[0]);
        while (dates[0].compareTo(dates[1]) < 0) {
            switch (mConfiguration.reportFrequency()) {
                case Day:
                    calendar.add(Calendar.DATE, 1);
                    break;
                case Week:
                    calendar.add(Calendar.DATE, 7);
                    break;
                case Month:
                    calendar.add(Calendar.MONTH, 1);
                    break;
                case Year:
                    calendar.add(Calendar.YEAR, 1);
                    break;
            }
            Date date = calendar.getTime();
            //Transactions
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(String.format(
                    "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date>=?) AND (Date<?) %s",
                    currencyStatement,
                    transactionsConditions), new Object[] { DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date) });
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Splits
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlSplits + " Date>=? AND Date<?", new Object[] { DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date) });
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Date = dates[0];
                item.Value = sum;
                items.add(item);

                int index = items.size() - 3;
                if (index > 0 && items.get(index).Value.compareTo(items.get(index + 1).Value) == 0
                        && items.get(index + 1).Value.compareTo(items.get(index + 2).Value) == 0) {
                    items.remove(index);
                }
            }

            mProgress.postValue(100 - (int)((dates[1].getTime() - date.getTime()) / total * 100));

            dates[0] = date;
        }
        mData.postValue(items);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

}
