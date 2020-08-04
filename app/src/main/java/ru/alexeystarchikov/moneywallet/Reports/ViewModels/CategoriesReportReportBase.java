package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.inject.Inject;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Reports.Models.CategoryChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class CategoriesReportReportBase extends CustomReportViewModel implements ReportItemTransaction {

    @Inject
    public CategoriesReportReportBase(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Categories
        int[] categoryIds = configuration.getCategories();
        List<Category> categories;
        if (categoryIds == null) {
            categories = getDefaultCategories();
        } else {
            categories = new ArrayList<>();
            for (int categoryId : categoryIds) {
                Category category = database.getCategoryDao().get(categoryId);
                if (category != null) {
                    categories.add(category);
                }
            }
        }
        boolean splitCategories = configuration.splitCategories();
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
        currency.setPreserveDecimals(preserveDecimals);

        StringBuilder transactionsConditions = new StringBuilder("(`Transaction`.CategoryCategoryID=?)");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder("(Split.CategoryCategoryID=?)");
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
        applyProjectsFilter(splitsConditions, "Split");
        applyConfirmationFilter(splitsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, transactionsConditions);
        String splitsQuery = String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, splitsConditions);

        List<CategoryChartItem> items = new ArrayList<>();
        for (int i = 0; i < categories.size(); ++i) {
            Category category = categories.get(i);
            if (category != null) {
                //Transactions
                Cursor cursor = database.query(
                        transactionsQuery,
                        new Object[]{category.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])});
                BigDecimal sum = BigDecimal.ZERO;
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();
                //Splits
                if (!StringUtils.isEmpty(splitsQuery)) {
                    cursor = database.query(
                            splitsQuery,
                            new Object[]{category.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])});
                    if (cursor.moveToNext()) {
                        sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                    }
                    cursor.close();
                }

                CategoryChartItem item = new CategoryChartItem(category.getId());
                item.Title = category.getName();
                item.Value = sum;
                items.add(item);
            }

            setProgress((int) ((double) i / categories.size() * 100));
        }

        //Summing subcategories
        for (int i = 0; i < items.size(); ++i) {
            CategoryChartItem item = items.get(i);
            item.ValueWithChilds = sumSubcategories(categories.get(i), items, categories, 0);
            if (!splitCategories) {
                //Only root categories. To view sum with children reassigning value
                item.Value = item.ValueWithChilds;
            }
            item.ValueText = currency.amountToText(item.Value);
        }

        //Removing items with zero values
        int i = 0;
        while (i < items.size()) {
            CategoryChartItem item = items.get(i);
            if (item.Value.compareTo(BigDecimal.ZERO) == 0 && (!splitCategories || item.ValueWithChilds.compareTo(BigDecimal.ZERO) == 0)) {
                items.remove(i);
                categories.remove(i);
            } else {
                ++i;
            }
        }

        if (!splitCategories) {
            //Removing subcategories
            Set<Integer> indicesToRemove = new HashSet<>();
            for (int i = 0; i < categories.size(); ++i) {
                Category category = categories.get(i);
                for (Category item : categories) {
                    if (category != item && !IntegerUtils.valueChanged(category.getParentId(), item.getId()) && !indicesToRemove.contains(i)) {
                        indicesToRemove.add(i);
                    }
                }
            }
            int shift = 0;
            for (int indexToRemove : indicesToRemove) {
                int index = indexToRemove - shift++;
                items.remove(index);
                categories.remove(index);
            }
            // i = 0;
            // while (i < categories.size()) {
            //     if (categories.get(i).getParentId() != null) {
            //         items.remove(i);
            //         categories.remove(i);
            //     } else {
            //         ++i;
            //     }
            // }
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
        for (Category category : newList) {
            reorderCategory(category, index, items, 0);
        }

        setResults(items);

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

    private BigDecimal sumSubcategories(Category category, List<CategoryChartItem> items, List<Category> categories, int level) {
        BigDecimal result = BigDecimal.ZERO;
        if (category != null && level < MAX_PARENT_LEVEL) {
            ChartItem item = findItem(category.getId(), items);
            if (item != null) {
                result = item.Value;
                for (int i = 0; i < items.size(); ++i) {
                    if (!IntegerUtils.valueChanged(categories.get(i).getParentId(), category.getId())) {
                        result = result.add(sumSubcategories(categories.get(i), items, categories, level + 1));
                    }
                }
            }
        }
        return result;
    }

    private void reorderCategory(Category category, int[] index, List<CategoryChartItem> list, int level) {
        CategoryChartItem item = findItem(category.getId(), list);
        if (item != null) {
            list.remove(item);
            list.add(index[0]++, item);
            char[] prefix = new char[5 * level];
            Arrays.fill(prefix, ' ');
            item.Title = new String(prefix) + item.Title;
            List<Category> subCategories = database.getCategoryDao().getSubcategories(category.getId());
            for (Category subCategory : subCategories) {
                reorderCategory(subCategory, index, list, level + 1);
            }
        }
    }

    @Override
    public SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem) {
        int[] categories;
        if (configuration.splitCategories()) {
            categories = new int[]{chartItem.Id};
        } else {
            List<Integer> ids = new ArrayList<>();
            fillCategories(chartItem.Id, ids);
            categories = new int[ids.size()];
            for (int i = 0; i < ids.size(); ++i) {
                categories[i] = ids.get(i);
            }
        }
        String formatted = Arrays.toString(categories).replace("[", "").replace("]", "");

        StringBuilder transactionsConditions = new StringBuilder(String.format("(`Transaction`.CategoryCategoryID IN (%s))", formatted));
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyProjectsFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder(String.format("(Split.CategoryCategoryID IN (%s))", formatted));
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
        applyProjectsFilter(splitsConditions, "Split");
        applyConfirmationFilter(splitsConditions);

        String transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions);
        String splitsQuery = String.format("SELECT `Transaction`.* FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", splitsConditions);

        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }

        return new SimpleSQLiteQuery(
                String.format("SELECT * FROM (%s UNION %s) GROUP BY TransactionID ORDER BY Date DESC",
                        transactionsQuery,
                        splitsQuery),
                new Object[]{
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1]),
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                }
        );
    }

    private void fillCategories(int parentId, List<Integer> ids) {
        ids.add(parentId);
        List<Category> categories = database.getCategoryDao().getSubcategories(parentId);
        for (Category category : categories) {
            fillCategories(category.getId(), ids);
        }
    }
}
