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
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class ReceiversReportViewModel extends CustomReportViewModel implements ReportItemTransaction {

    @Inject
    ReceiversReportViewModel(Application application, MoneyWalletDatabase database) {
        super(application, database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        };
    }

    @Override
    void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Receivers
        int[] receiverIds = configuration.getReceivers();
        List<Receiver> receivers;
        if (receiverIds == null) {
            receivers = database.getReceiverDao().all();
        } else {
            receivers = new ArrayList<>();
            for (int receiverId : receiverIds) {
                Receiver receiver = database.getReceiverDao().get(receiverId);
                if (receiver != null) {
                    receivers.add(receiver);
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

        StringBuilder transactionsConditions = new StringBuilder("`Transaction`.ReceiverReceiverID=?");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        applyAccountsFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, transactionsConditions);

        List<ChartItem> items = new ArrayList<>();
        for (int i = 0; i < receivers.size(); ++i) {
            Receiver receiver = receivers.get(i);
            if (receiver != null) {
                //Transactions
                Cursor cursor = database.query(
                        transactionsQuery,
                        new Object[]{receiver.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])}
                );
                BigDecimal sum = BigDecimal.ZERO;
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();

                ChartItem item = new ChartItem();
                item.Id = receiver.getId();
                item.Title = receiver.getName();
                item.Value = sum;
                item.ValueText = currency.amountToText(item.Value);
                items.add(item);
            }

            progressData.postValue((int) ((double) i / receivers.size() * 100));
        }

        //Removing items with zero values
        int i = 0;
        while (i < items.size()) {
            ChartItem item = items.get(i);
            if (item.Value.compareTo(BigDecimal.ZERO) == 0) {
                items.remove(i);
                receivers.remove(i);
            } else {
                ++i;
            }
        }

        reportItemsData.postValue(items);

        //Calculating total value
        BigDecimal totalValue = BigDecimal.ZERO;
        for (i = 0; i < items.size(); ++i) {
            totalValue = totalValue.add(items.get(i).Value);
        }
        updateTotalValueText(currency.amountToText(totalValue));
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public boolean hasPieView() {
        return true;
    }

    @Override
    public SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem) {
        StringBuilder transactionsConditions = new StringBuilder("(`Transaction`.ReceiverReceiverID=?)");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        applyAccountsFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);

        String transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions);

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
