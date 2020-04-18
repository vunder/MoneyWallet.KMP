package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Application;
import android.database.Cursor;

import androidx.preference.PreferenceManager;
import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Tag;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class TagsReportViewModel extends CustomReportViewModel implements ReportItemTransaction {
    @Inject
    TagsReportViewModel(Application application, MoneyWalletDatabase database) {
        super(application, database);
    }

    @Override
    void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Receivers
        int[] tagIds = configuration.getTags();
        List<Tag> tags;
        if (tagIds == null) {
            tags = database.getTagDao().all();
        } else {
            tags = new ArrayList<>();
            for (int tagId : tagIds) {
                Tag tag = database.getTagDao().get(tagId);
                if (tag != null) {
                    tags.add(tag);
                }
            }
        }
        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Currency
        int currencyId = configuration.getCurrencyId();
        Currency currency = currencyId > -1
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();
        boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        currency.setPreserveDecimals(preserveDecimals);

        StringBuilder transactionsConditions = new StringBuilder("(TagTransaction.TagId=?)");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE %s", currencyStatement, transactionsConditions);

        List<ChartItem> items = new ArrayList<>();
        for (int i = 0; i < tags.size(); ++i) {
            Tag tag = tags.get(i);
            if (tag != null) {
                //Transactions
                Cursor cursor = database.query(
                        transactionsQuery,
                        new Object[]{tag.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])}
                );
                BigDecimal sum = BigDecimal.ZERO;
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();

                ChartItem item = new ChartItem();
                item.Id = tag.getId();
                item.Title = tag.getName();
                item.Value = sum;
                item.ValueText = currency.amountToText(item.Value);
                items.add(item);
            }

            progressData.postValue((int) ((double) i / tags.size() * 100));
        }

        //Removing items with zero values
        int i = 0;
        while (i < items.size()) {
            ChartItem item = items.get(i);
            if (item.Value.compareTo(BigDecimal.ZERO) == 0) {
                items.remove(i);
                tags.remove(i);
            } else {
                ++i;
            }
        }

        reportItemsData.postValue(items);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.AtLeastOneTag,
                ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
                ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
                ReportSettings.ReportCurrency
        };
    }

    @Override
    public boolean hasBarView() {
        return true;
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem) {
        StringBuilder transactionsConditions = new StringBuilder("(TagTransaction.TagId=?)");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);

        String transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE %s", transactionsConditions);

        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }

        return new SimpleSQLiteQuery(
                transactionsQuery,
                new Object[]{
                        chartItem.Id,
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                }
        );
    }
}
