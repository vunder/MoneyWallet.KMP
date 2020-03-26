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

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.DynamicsInCategoryChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class DynamicsInCategoriesReportViewModel extends CustomReportViewModel {

    @Inject
    DynamicsInCategoriesReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Categories
        int[] categoryIds = configuration.getCategories();
        List<Category> categories;
        if (categoryIds == null) {
            //Getting top frequent categories
            categories = CategoryHelper.getTopFrequentCategories(database);
        } else {
            categories = new ArrayList<>();
            for (int categoryId : categoryIds) {
                Category category = database.getCategoryDao().get(categoryId);
                if (category != null) {
                    categories.add(category);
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

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        StringBuilder transactionsConditions = new StringBuilder();
        transactionsConditions.append("(`Transaction`.CategoryCategoryID IN (%s))");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        transactionsConditions.append(" AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitConditions = new StringBuilder();
        splitConditions.append("(Split.CategoryCategoryID IN (%s))");
        splitConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitConditions);
        applyReceiversFilter(splitConditions);
        applyProjectsFilter(splitConditions, "Split.ProjectProjectID");
        applyConfirmationFilter(splitConditions);

        List<ChartItem> items = new ArrayList<>();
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

        for (int i = 0; i < categories.size(); ++i) {
            Category category = categories.get(i);

            DynamicsInCategoryChartItem chartItem = new DynamicsInCategoryChartItem();
            chartItem.Id = category.getId();
            chartItem.Title = category.getName();

            String transactionsQuery = String.format(
                    "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s",
                    currencyStatement,
                    String.format(transactionsConditions.toString(), "[" + category.getId() + "]")
            );
            String splitsQuery = String.format(
                    "SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s",
                    currencyStatement,
                    String.format(splitConditions.toString(), "[" + category.getId() + "]")
            );

            while (dates[0].compareTo(dates[1]) < 0) {
                if (!configuration.isAllTheTime(this.getDateRange())) {
                    configuration.getDateRange(dates, this.getDateRange());
                } else {
                    getAllDateRange(dates);
                }
                double totalDate = dates[1].getTime() - dates[0].getTime();
                Calendar calendar = Calendar.getInstance(Locale.getDefault());
                calendar.setTime(dates[0]);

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

                BigDecimal sum = BigDecimal.ZERO;
                Cursor cursor = database.query(
                        transactionsQuery,
                        new Object[]{DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)}
                );
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();

                cursor = database.query(
                        String.format(splitsQuery, "[" + category.getId() + "]"),
                        new Object[]{DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)}
                );
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();

//                CategoryChartItem item = new CategoryChartItem(category.getId());
//                item.Title = sdf.format(item.Date);
//                item.Title = category.getName();
//                item.Value = sum;
//                items.add(item);
                dates[0] = date;

                float dateProgress = 1 - (int) ((dates[1].getTime() - date.getTime()) / totalDate);
                float categoryProgress = (float) i / categories.size();
                int p = (int) (100 * (categoryProgress * totalDate + dateProgress));
                progressData.postValue(p);
            }

            items.add(chartItem);
        }
        reportItemsData.postValue(items);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.SeveralCategories, ReportSettings.IncludeSubcategories,
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

    @Override
    public boolean hasBarView() {
        return true;
    }
}
