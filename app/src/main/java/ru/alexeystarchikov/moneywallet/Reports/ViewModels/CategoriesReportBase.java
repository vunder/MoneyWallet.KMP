package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Utils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class CategoriesReportBase extends CustomReportViewModel {

    @Inject
    public CategoriesReportBase(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (!mDatabase.getTransactionDao().hasTransaction())
            return;

        //Categories
        int[] categoryIds = mConfiguration.getCategories();
        if (categoryIds == null) {
            List<Category> categories = getDefaultCategories();
            categoryIds = new int[categories.size()];
            for (int i = 0; i < categories.size(); ++i) {
                categoryIds[i] = categories.get(i).getId();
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

        StringBuilder transactionsConditions = new StringBuilder("(\"Transaction\".CategoryCategoryID=?)");
        transactionsConditions.append(" AND (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?)");
        transactionsConditions.append(" AND (\"Transaction\".OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder("(Split.CategoryCategoryID=?)");
        splitsConditions.append(" AND (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?)");
        splitsConditions.append(" AND (\"Transaction\".OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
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
        double total = categoryIds.length;
        for (int i = 0; i < categoryIds.length; ++i) {
            Category category = mDatabase.getCategoryDao().get(categoryIds[i]);
            //Transactions
            Cursor cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                    transactionsQuery,
                    new Object[] { categoryIds[i], DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]) });
            BigDecimal sum = BigDecimal.ZERO;
            if (cursor.moveToNext()) {
                sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
            }
            //Splits
            if (!Utils.isEmpty(splitsQuery)) {
                cursor = mDatabase.getOpenHelper().getReadableDatabase().query(
                        splitsQuery,
                        new Object[]{ categoryIds[i], DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])});
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
            }

            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                ChartItem item = new ChartItem();
                item.Title = mDatabase.getCategoryDao().get(categoryIds[i]).getName();
                item.Value = sum;
                items.add(item);
            }

            mProgress.postValue((int)((double)i / categoryIds.length * 100));
        }
        mPieData.postValue(items);
    }

    @Override
    public boolean hasPieView() {
        return true;
    }

    protected List<Category> getDefaultCategories() {
        return null;
    }
}
