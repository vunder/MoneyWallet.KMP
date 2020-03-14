package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.util.Date;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ReceiversReportViewModel extends CustomReportViewModel implements ReportItemTransaction {

    @Inject
    ReceiversReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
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
