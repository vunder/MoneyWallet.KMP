package ru.alexeystarchikov.moneywallet.helpers;

import android.util.Log;

import androidx.sqlite.db.SimpleSQLiteQuery;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;

public final class CategoryHelper {
    private static final String TAG = CategoryHelper.class.getSimpleName();
    private static final int MAX_PARENT_LEVEL = 128;

    public static String getFullName(Category category, List<Category> categories) {
        StringBuilder builder = new StringBuilder(100);
        int level = 0;
        while (category != null) {
            builder.insert(0, category.getName());
            if (level > MAX_PARENT_LEVEL) {
                Log.e(TAG, "Reached maximum level for category id=" + category.getId() + " fullname=" + category.getFullName());
                break;
            }
            if (category.getParentId() != null) {
                builder.insert(0, ":");
                ++level;
                for (int i = 0; i < categories.size(); ++i) {
                    if (categories.get(i).getId() == category.getParentId()) {
                        category = categories.get(i);
                        break;
                    }
                }
            } else {
                category = null;
            }
        }
        return builder.toString();
    }

    public static List<Category> getTopFrequentCategories(MoneyWalletDatabase database) {
        return getTopFrequentCategories(5, database);
    }

    private static List<Category> getTopFrequentCategories(int topLimit, MoneyWalletDatabase database) {
        String query = "SELECT Category.* FROM " +
                "(" +
                "SELECT category, SUM(count) AS count FROM " +
                "(" +
                "SELECT CategoryCategoryID AS category, COUNT() AS count FROM `Transaction` WHERE (Date > ?) AND (NOT category IS NULL) GROUP BY category " +
                "UNION ALL " +
                "SELECT Split.CategoryCategoryID AS category, COUNT() AS count FROM Split INNER JOIN `Transaction` ON (`Transaction`.TransactionID=Split.ParentTransactionTransactionID) AND (`Transaction`.Date > ?) WHERE (NOT category IS NULL) GROUP BY category " +
                ") " +
                "GROUP BY category " +
                "ORDER BY count DESC " +
                ") " +
                "INNER JOIN Category ON Category.CategoryID=category " +
                "LIMIT " + topLimit;
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.add(Calendar.DATE, -90);
        return database.getCategoryDao().query(new SimpleSQLiteQuery(query, new Object[]{DateTypeConverter.toString(calendar.getTime())}));
    }
}
