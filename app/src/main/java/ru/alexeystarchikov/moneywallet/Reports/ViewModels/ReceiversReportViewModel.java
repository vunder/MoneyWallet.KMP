package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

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
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class ReceiversReportViewModel extends CustomReportViewModel implements ReportItemTransaction {

    @Inject
    ReceiversReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

    @Override
    void updateInternal() {
        if (mDatabase.getTransactionDao().noTransactions())
            return;

        //Receivers
        int[] receiverIds = mConfiguration.getReceivers();
        List<Receiver> receivers;
        if (receiverIds == null) {
            receivers = mDatabase.getReceiverDao().all();
        } else {
            receivers = new ArrayList<>();
            for (int receiverId : receiverIds) {
                Receiver receiver = mDatabase.getReceiverDao().get(receiverId);
                if (receiver != null) {
                    receivers.add(receiver);
                }
            }
        }
        //Date range
        Date[] dates = new Date[2];
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            mConfiguration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Currency
        int currencyId = mConfiguration.getCurrencyId();
        Currency currency = currencyId > -1
                ? mDatabase.getCurrencyDao().get(currencyId)
                : mDatabase.getCurrencyDao().getMainCurrency();

        StringBuilder transactionsConditions = new StringBuilder("`Transaction`.ReceiverReceiverID=?");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);
        transactionsConditions.append(" AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder("(`Transaction`.ReceiverReceiverID=?)");
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyCategoriesFilter(splitsConditions);
        applyProjectsFilter(splitsConditions);
        applyConfirmationFilter(splitsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, transactionsConditions);
        String splitsQuery = String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, splitsConditions);

        List<ChartItem> items = new ArrayList<>();
        for (int i = 0; i < receivers.size(); ++i) {
            Receiver receiver = receivers.get(i);
            if (receiver != null) {
                //Transactions
                Cursor cursor = mDatabase.query(
                        transactionsQuery,
                        new Object[]{receiver.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])}
                );
                BigDecimal sum = BigDecimal.ZERO;
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();
                //Splits
                if (!StringUtils.isEmpty(splitsQuery)) {
                    cursor = mDatabase.query(
                            splitsQuery,
                            new Object[]{receiver.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])}
                    );
                    if (cursor.moveToNext()) {
                        sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                    }
                    cursor.close();
                }

                ChartItem item = new ChartItem();
                item.Id = receiver.getId();
                item.Title = mDatabase.getReceiverDao().get(receiver.getId()).getName();
                item.Value = sum;
                item.ValueText = currency.amountToText(item.Value);
                items.add(item);
            }

            mProgress.postValue((int) ((double) i / receivers.size() * 100));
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

        mData.postValue(items);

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
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder("(`Transaction`.ReceiverReceiverID=?)");
        splitsConditions.append(" (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyCategoriesFilter(splitsConditions);
        applyProjectsFilter(splitsConditions);
        applyConfirmationFilter(splitsConditions);

        String transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions);
        String splitsQuery = String.format("SELECT `Transaction`.* FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", splitsConditions);

        //Date range
        Date[] dates = new Date[2];
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            mConfiguration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }

        return new SimpleSQLiteQuery(
                String.format("SELECT * FROM (%s UNION %s) GROUP BY TransactionID ORDER BY Date DESC",
                        transactionsQuery,
                        splitsQuery),
                new Object[]{
                        chartItem.Id,
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1]),
                        chartItem.Id,
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                }
        );
    }
}
