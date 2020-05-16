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
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.AccountChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class AccountBalanceReportViewModel extends CustomReportViewModel {

    @Inject
    AccountBalanceReportViewModel(Application application, MoneyWalletDatabase database) {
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
        //Accounts
        int[] accounts = configuration.getAccounts();
        if (accounts == null) {
            List<Integer> ids = new ArrayList<>();
            for (Account account : database.getAccountDao().all()) {
                if (!account.isOpen())
                    continue;
                if (ids.size() >= 3)
                    break;
                ids.add(account.getId());
            }
            if (!ids.isEmpty()) {
                accounts = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    accounts[i] = ids.get(i);
                }
            }
        }
        if (accounts == null || accounts.length <= 0)
            return;
        //Currency
        int currencyId = configuration.getCurrencyId();
        Currency currency = currencyId > -1
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();
        boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        currency.setPreserveDecimals(preserveDecimals);

        StringBuilder transactionsConditions = new StringBuilder();
        StringBuilder splitsConditions = new StringBuilder();
        applyReceiversFilter(transactionsConditions);
        boolean hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction");
        boolean hasProjects = applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);

        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n");
            applyReceiversFilter(splitsConditions);
            applyCategoriesFilter(splitsConditions, "Split");
            applyProjectsFilter(splitsConditions, "Split");
            applyConfirmationFilter(splitsConditions);
        }

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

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

        List<AccountChartItem> items = new ArrayList<>();
        Date sd = dates[0];
        for (int accountId : accounts) {
            Account account = database.getAccountDao().get(accountId);
            if (account == null)
                continue;

            dates[0] = sd;
            AccountChartItem chartItem = new AccountChartItem(accountId, account.getName());
            BigDecimal sum = BigDecimal.ZERO;
            Cursor cursor = database.query(
                    String.format(
                            "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date<?) %s",
                            currencyStatement,
                            transactionsConditions),
                    new Object[]{accountId, DateTypeConverter.toString(dates[0])}
            );
            if (cursor.moveToNext()) {
                sum = BigDecimal.valueOf(cursor.getDouble(0));
            }
            if (hasCategories || hasProjects) {
                cursor = database.query(
                        String.format(
                                "SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date<?) %s",
                                currencyStatement,
                                splitsConditions),
                        new Object[]{accountId, DateTypeConverter.toString(dates[0])}
                );
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
            }
            cursor.close();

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
                cursor = database.query(
                        String.format(
                                "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) %s",
                                currencyStatement,
                                transactionsConditions),
                        new Object[]{accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)}
                );
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();
                //Splits
                if (hasCategories || hasProjects) {
                    cursor = database.query(
                            String.format(
                                    "SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date>=?) AND (Date<?) %s",
                                    currencyStatement,
                                    splitsConditions),
                            new Object[]{accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)}
                    );
                    if (cursor.moveToNext()) {
                        sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                    }
                    cursor.close();
                }
                //Creating chart item
                if (sum.compareTo(BigDecimal.ZERO) != 0) {
                    ChartItem item = new ChartItem();
                    item.Date = dates[0];
                    item.Value = sum;
                    item.Title = sdf.format(item.Date);
                    item.ValueText = currency.amountToText(item.Value);
                    chartItem.Data.add(item);

                    int index = chartItem.Data.size() - 3;
                    if (index > 0 && chartItem.Data.get(index).Value.compareTo(chartItem.Data.get(index + 1).Value) == 0
                            && chartItem.Data.get(index + 1).Value.compareTo(chartItem.Data.get(index + 2).Value) == 0) {
                        chartItem.Data.remove(index);
                    }
                }

                setProgress(100 - (int) ((dates[1].getTime() - date.getTime()) / total / accounts.length * 100));

                dates[0] = date;
            }
            items.add(chartItem);
        }
        setResults(items);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.SeveralAccounts,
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
}
