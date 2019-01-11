package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.CategoryChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Utils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class CategoriesReportBase extends CustomReportViewModel {

    //@SuppressWarnings("WeakerAccess")
    @Inject
    CategoriesReportBase(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (!mDatabase.getTransactionDao().hasTransaction())
            return;

        //Categories
        int[] categoryIds = mConfiguration.getCategories();
        List<Category> categories;
        if (categoryIds == null) {
            categories = getDefaultCategories();
            categoryIds = new int[categories.size()];
            for (int i = 0; i < categories.size(); ++i) {
                categoryIds[i] = categories.get(i).getId();
            }
        } else {
            categories = new ArrayList<>(categoryIds.length);
            for (int i = 0; i < categoryIds.length; ++i) {
                categories.set(i, mDatabase.getCategoryDao().get(categoryIds[i]));
            }
        }
        boolean splitCategories = mConfiguration.splitCategories();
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

        List<CategoryChartItem> items = new ArrayList<>();
        for (int i = 0; i < categoryIds.length; ++i) {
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

//            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                CategoryChartItem item = new CategoryChartItem(categoryIds[i]);
                item.Title = mDatabase.getCategoryDao().get(categoryIds[i]).getName();
                item.Value = sum;
                items.add(item);
//            }

            mProgress.postValue((int)((double)i / categoryIds.length * 100));
        }

        //Summing subcategories
        for (Category category : categories) {
            CategoryChartItem item = findItem(category.getId(), items);
            if (item != null) {
                item.ValueWithChilds = sumSubcategories(category, items);
                item.ValueText = currency.amountToText(item.Value);
            }
        }

        if (!splitCategories) {
            //Removing subcategories
            int i = 0;
            while (i < categories.size()) {
                if (categories.get(i).getParentId() != null) {
                    ChartItem item = findItem(categories.get(i).getId(), items);
                    items.remove(item);
                    categories.remove(i);
                } else {
                    ++i;
                }
            }
            categoryIds = new int[categories.size()];
            for (i = 0; i < categories.size(); ++i) {
                categoryIds[i] = categories.get(i).getId();
            }
        }
        //Reordering categories as a tree
        List<Category> newList = new ArrayList<>();
        for (Category category : categories) {
            if (category.getParentId() == null) {
                newList.add(category);
            }
        }
        Collections.sort(newList, (c1, c2) -> c1.getName().compareTo(c2.getName()));

        int[] index = {0};
        for (Category category : newList)
        {
            reorderCategory(category, index, items, 0);
        }

        mData.postValue(items);
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public boolean hasPieView() {
        return true;
    }

    protected List<Category> getDefaultCategories() {
        return null;
    }

    private CategoryChartItem findItem(int categoryId, List<CategoryChartItem> items) {
        for (int i = 0; i < items.size(); ++i) {
            CategoryChartItem item = items.get(i);
            if (item.Id == categoryId) {
                return item;
            }
        }
        return null;
    }

    private BigDecimal sumSubcategories(Category category, List<CategoryChartItem> items) {
        BigDecimal result = BigDecimal.ZERO;
        ChartItem item = findItem(category.getId(), items);
        if (item != null) {
            result = item.Value;
            List<Category> children = mDatabase.getCategoryDao().getSubcategories(category.getId());
            for (Category child : children) {
                result = result.add(sumSubcategories(child, items));
            }
        }
        return result;
    }

    private void reorderCategory(Category category, int[] index, List<CategoryChartItem> list, int level) {
        CategoryChartItem item = findItem(category.getId(), list);
        if (item != null)
        {
            list.remove(item);
            list.add(index[0]++, item);
            char[] prefix = new char[4 * level];
            Arrays.fill(prefix, ' ');
            item.Title = new String(prefix) +  item.Title;
            List<Category> subCategories = mDatabase.getCategoryDao().getSubcategories(category.getId());
            for (Category subCategory : subCategories)
            {
                reorderCategory(subCategory, index, list, level + 1);
            }
        }
    }
}
