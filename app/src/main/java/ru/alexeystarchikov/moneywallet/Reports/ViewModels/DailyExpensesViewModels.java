package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;
import android.util.Log;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration;
import ru.alexeystarchikov.moneywallet.Utils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class DailyExpensesViewModels extends CustomReportViewModel {

    private String TAG = DailyExpensesViewModels.class.getSimpleName();

    @Inject
    DailyExpensesViewModels(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (!mDatabase.getTransactionDao().hasTransaction())
            return;

        //Date range
        Date[] dates = new Date[2];
        Log.d(TAG, "mConfiguration.isAllTheTime(this.getDateRange()[" + this.getDateRange() + "])=" + mConfiguration.isAllTheTime(this.getDateRange()));
        if (this.getConfiguration().getPreferences().contains(ReportConfiguration.DateRangeName)) {
            Log.d(TAG, "mPreferences[DateRangeName]=" + ReportDateRange.values()[this.getConfiguration().getPreferences().getInt(ReportConfiguration.DateRangeName, 0)]);
        }
        Log.d(TAG, "mPreferences[DateRangeStartName]=" + this.getConfiguration().getPreferences().getString(ReportConfiguration.DateRangeStartName, ""));
        Log.d(TAG, "mPreferences[DateRangeEndName]=" + this.getConfiguration().getPreferences().getString(ReportConfiguration.DateRangeEndName, ""));
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            mConfiguration.getDateRange(dates, this.getDateRange());
            Log.d(TAG, "mConfiguration.getDateRange(dates, this.getDateRange())=[" + dates[0] + "," + dates[1] + "]");
        } else {
            getAllDateRange(dates);
            Log.d(TAG, "getAllDateRange(dates)=[" + dates[0] + "," + dates[1] + "] ");
        }
        //Currency
        int currencyId = mConfiguration.getCurrencyId();
        Currency currency = currencyId > -1
                ? mDatabase.getCurrencyDao().get(currencyId)
                : mDatabase.getCurrencyDao().getMainCurrency();

        StringBuilder transactionsConditions = new StringBuilder("(\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (\"Transaction\".OtherTransactionTransactionID IS NULL) AND (\"Transaction\".Amount<0)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);

        StringBuilder splitsConditions = new StringBuilder("(\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (\"Transaction\".OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)");
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
        applyCategoriesFilter(splitsConditions);
        applyProjectsFilter(splitsConditions);
        applyConfirmationFilter(splitsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE %s", currencyStatement, transactionsConditions);
        String splitsQuery = String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE %s", currencyStatement, splitsConditions);

        List<ChartItem> items = new ArrayList<>();
        double total = dates[1].getTime() - dates[0].getTime();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(dates[0]);
        while (dates[0].compareTo(dates[1]) < 0) {
            switch (getFrequency()) {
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
            Cursor cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                    transactionsQuery,
                    new Object[] { DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date) });
            BigDecimal sum = BigDecimal.ZERO;
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Splits
            if (!Utils.isEmpty(splitsQuery)) {
                cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                        splitsQuery,
                        new Object[]{DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)});
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Date = dates[0];
                item.Value = sum.abs();
                items.add(item);

                int index = items.size() - 3;
                if (index > 0 && items.get(index).Value.compareTo(items.get(index + 1).Value) == 0
                        && items.get(index + 1).Value.compareTo(items.get(index + 2).Value) == 0) {
                    items.remove(index);
                }
            }

            if (total > 0) {
                mProgress.postValue(100 - (int) ((dates[1].getTime() - date.getTime()) / total * 100));
            }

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

    @Override
    public ReportDateRange getDefaultDateRange() {
        return ReportDateRange.Year;
    }

}
