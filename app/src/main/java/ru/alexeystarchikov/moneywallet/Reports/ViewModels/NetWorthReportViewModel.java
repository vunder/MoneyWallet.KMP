package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Application;
import android.database.Cursor;

import androidx.preference.PreferenceManager;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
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
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class NetWorthReportViewModel extends CustomReportViewModel {

    @Inject
    NetWorthReportViewModel(Application application, MoneyWalletDatabase database) {
        super(application, database);
    }

    @Override
    void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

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

        StringBuilder transactionsConditions = new StringBuilder();
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        boolean hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction");
        boolean hasProjects = applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);

        StringBuilder splitsConditions = new StringBuilder();
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n");
        }
        applyTagsFilter(transactionsConditions);
        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        //Getting initial value
        Cursor cursor = database.query(
                String.format(
                        "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date<?) %s",
                        currencyStatement,
                        transactionsConditions),
                new Object[]{DateTypeConverter.toString(dates[0])});
        BigDecimal sum = BigDecimal.ZERO;
        if (cursor.moveToNext()) {
            sum = BigDecimal.valueOf(cursor.getDouble(0));
        }
        cursor.close();

        if (hasCategories || hasProjects) {
            applyAccountsFilter(splitsConditions);
            applyReceiversFilter(splitsConditions);
            applyCategoriesFilter(splitsConditions, "Split");
            applyProjectsFilter(splitsConditions, "Split");
            applyConfirmationFilter(splitsConditions);
            cursor = database.query(
                    String.format(
                            "SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date<?) %s",
                            currencyStatement,
                            splitsConditions),
                    new Object[]{DateTypeConverter.toString(dates[0])});
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            cursor.close();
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
            cursor = database.query(
                    String.format(
                            "SELECT total(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date>=?) AND (Date<?) %s",
                            currencyStatement,
                            transactionsConditions),
                    new Object[]{DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)});
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            cursor.close();
            //Splits
            if (hasCategories || hasProjects) {
                cursor = database.query(
                        String.format(
                                "SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID WHERE (Date>=?) AND (Date<?) %s",
                                currencyStatement,
                                splitsConditions),
                        new Object[]{DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)});
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Id = items.size();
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

            progressData.postValue(100 - (int) ((dates[1].getTime() - date.getTime()) / total * 100));

            dates[0] = date;
        }
        reportItemsData.postValue(items);

        //Calculating total value
        BigDecimal totalValue = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); ++i) {
            totalValue = totalValue.add(items.get(i).Value);
        }
        updateTotalValueText(currency.amountToText(totalValue));
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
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
}
