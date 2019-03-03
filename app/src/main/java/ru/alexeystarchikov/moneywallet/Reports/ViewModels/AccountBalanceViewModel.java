package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class AccountBalanceViewModel extends CustomReportViewModel {

    @Inject
    AccountBalanceViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (!mDatabase.getTransactionDao().hasTransaction())
            return;

        //Date range
        Date[] dates = new Date[2];
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            mConfiguration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Account
        int accountId = mConfiguration.getAccountId();
        if (accountId <= 0) {
            Account account = mDatabase.getAccountDao().first();
            if (account == null)
                return;
            accountId = account.getId();
        }
        //Currency
        int currencyId = mConfiguration.getCurrencyId();
        Currency currency = currencyId > -1
                ? mDatabase.getCurrencyDao().get(currencyId)
                : mDatabase.getCurrencyDao().getMainCurrency();

        StringBuilder transactionsConditions = new StringBuilder();
        StringBuilder splitsConditions = new StringBuilder();
        applyReceiversFilter(transactionsConditions);
        boolean hasCategories = applyCategoriesFilter(transactionsConditions);
        boolean hasProjects = applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);

        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n");
            applyReceiversFilter(splitsConditions);
            applyCategoriesFilter(splitsConditions);
            applyProjectsFilter(splitsConditions);
            applyConfirmationFilter(splitsConditions);
        }

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        BigDecimal sum = BigDecimal.ZERO;
        Cursor cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                String.format(
                        "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (AccountAccountID=?) AND (Date<?) %s",
                        currencyStatement,
                        transactionsConditions),
                new Object[] { accountId, DateTypeConverter.toString(dates[0]) }
                );
        if (cursor.moveToNext()) {
            sum = BigDecimal.valueOf(cursor.getDouble(0));
        }
        if (hasCategories || hasProjects) {
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                    String.format(
                            "SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (\"Transaction\"AccountAccountID=?) AND (Date<?) %s",
                            currencyStatement,
                            splitsConditions),
                    new Object[] { accountId, DateTypeConverter.toString(dates[0]) }
            );
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
        }

        List<ChartItem> items = new ArrayList<>();
        double total = dates[1].getTime() - dates[0].getTime();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(dates[0]);
        DateFormat sdf = SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault());
        switch (getFrequency()) {
            case Day:
            case Week:
                sdf = new SimpleDateFormat("d MMMM", Locale.getDefault());
                break;
            case Month:
                sdf = new SimpleDateFormat("MMM yy", Locale.getDefault());
                break;
            case Year:
                sdf = new SimpleDateFormat("yyyy", Locale.getDefault());
                break;
        }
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
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                    String.format(
                            "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) %s",
                            currencyStatement,
                            transactionsConditions),
                            new Object[] { accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date) }
            );
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Splits
            if (hasCategories || hasProjects) {
                cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                        String.format(
                                "SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (\"Transaction\".AccountAccountID=?) AND (Date>=?) AND (Date<?) %s",
                                currencyStatement,
                                splitsConditions),
                        new Object[] { accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date) }
                );
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Date = dates[0];
                item.Value = sum;
                item.Title = sdf.format(item.Date);
                item.ValueText = currency.amountToText(item.Value);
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
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.SingleAccount,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

    @Override
    public ReportDateRange getDefaultDateRange() {
        return ReportDateRange.Year;
    }

    @Override
    public boolean hasLineView() {
        return true;
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem) {
        int accountId = mConfiguration.getAccountId();
        if (accountId <= 0) {
            Account account = mDatabase.getAccountDao().first();
            if (account == null)
                return null;
            accountId = account.getId();
        }

        StringBuilder transactionsConditions = new StringBuilder();
        StringBuilder splitsConditions = new StringBuilder();
        applyReceiversFilter(transactionsConditions);
        boolean hasCategories = applyCategoriesFilter(transactionsConditions);
        boolean hasProjects = applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);

        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n");
            applyReceiversFilter(splitsConditions);
            applyCategoriesFilter(splitsConditions);
            applyProjectsFilter(splitsConditions);
            applyConfirmationFilter(splitsConditions);
        }

        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(chartItem.Date);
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

        SupportSQLiteQuery query = new SimpleSQLiteQuery(String.format(
                        "SELECT \"Transaction\".* FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) %s ORDER BY \"Transaction\".Date DESC",
                        transactionsConditions),
                new Object[] { accountId, DateTypeConverter.toString(chartItem.Date), DateTypeConverter.toString(calendar.getTime()) }
        );

        return query;
    }
}
