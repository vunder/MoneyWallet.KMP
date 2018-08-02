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
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class NetWorthViewModel extends CustomReportViewModel {

    public NetWorthViewModel(ReportPresenter presenter, MoneyWalletDatabase database) {
        super(presenter, database);
    }

    @Override
    void updateInternal() {
        String sqlTransactions = "SELECT total(Split.Amount * " +
                "(" + SQLQueryHelper.getCurrencyRateStatement() + "))" +
                " FROM Split" +
                " JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID" +
                " JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID" +
                " WHERE" +
                " ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0) AND";
        String sqlSplits = "SELECT total(\"Transaction\".Amount * " +
                "(" + SQLQueryHelper.getCurrencyRateStatement() + "))" +
                " FROM \"Transaction\"" +
                " JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID" +
                " WHERE";
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        Date endDate = calendar.getTime();
        calendar.add(Calendar.MONTH, -6);
        Date startDate = calendar.getTime();
        //Getting initial value
        Cursor cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlTransactions + " Date<?", new Object[] { DateTypeConverter.toString(startDate) });
        BigDecimal sum = BigDecimal.ZERO;
        if (cursor.moveToNext()) {
            sum = BigDecimal.valueOf(cursor.getDouble(0));
        }
        cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlSplits + " Date<?", new Object[] { DateTypeConverter.toString(startDate) });
        if (cursor.moveToNext()) {
            sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
        }
        List<ChartItem> items = new ArrayList<>();
        double total = endDate.getTime() - startDate.getTime();
        while (startDate.compareTo(endDate) < 0) {
            calendar.add(Calendar.MONTH, 1);
            Date date = calendar.getTime();
            //Transactions
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlTransactions + " Date>=? AND Date<?", new Object[] { DateTypeConverter.toString(startDate), DateTypeConverter.toString(date) });
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Splits
            cursor = mDatabase.getOpenHelper().getReadableDatabase().query(sqlSplits + " Date>=? AND Date<?", new Object[] { DateTypeConverter.toString(startDate), DateTypeConverter.toString(date) });
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Date = startDate;
                item.Value = sum;
                items.add(item);

                int index = items.size() - 3;
                if (index > 0 && items.get(index).Value.compareTo(items.get(index + 1).Value) == 0
                        && items.get(index + 1).Value.compareTo(items.get(index + 2).Value) == 0) {
                    items.remove(index);
                }
            }

            mProgress.postValue(100 - (int)((endDate.getTime() - date.getTime()) / total * 100));

            startDate = date;
        }
        mData.postValue(items);
    }
}
