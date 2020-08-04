package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.RawQuery;
import androidx.room.Update;
import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public abstract class CategoryDao {

    @Insert
    public abstract long add(Category category);

    @Insert
    public abstract long[] add(List<Category> categories);

    @Update
    public abstract void update(Category category);

    @Update
    public abstract void update(List<Category> categories);

    @Delete
    public abstract void delete(Category category);

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    public abstract List<Category> all();

    @Query("SELECT * FROM Category WHERE IsIncome=1 ORDER BY FullName")
    public abstract List<Category> allIncome();

    @Query("SELECT * FROM Category WHERE IsIncome=0 ORDER BY FullName")
    public abstract List<Category> allExpense();

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    public abstract LiveData<List<Category>> getAll();

    @Query("SELECT * FROM Category WHERE FullName LIKE '%' || :query || '%' ORDER BY IsIncome DESC, FullName")
    public abstract LiveData<List<Category>> getAll(String query);

    @Query("SELECT count() > 0 FROM Category")
    public abstract Boolean hasItems();

    @Query("SELECT count() > 0 FROM Category")
    public abstract boolean hasAny();

    @Query("SELECT * FROM Category WHERE CategoryID=:id")
    public abstract Category get(Integer id);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID IS NULL AND Name LIKE '%' || :name || '%'")
    public abstract Category find(String name);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:parentId AND Name LIKE '%' || :name || '%'")
    public abstract Category find(String name, int parentId);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:categoryId ORDER BY Name")
    public abstract List<Category> getSubcategories(int categoryId);

    @RawQuery(observedEntities = Category.class)
    public abstract List<Category> query(SupportSQLiteQuery query);

    public List<Category> getTopFrequentCategories(int topLimit) {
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
        return query(new SimpleSQLiteQuery(query, new Object[]{DateTypeConverter.toString(calendar.getTime()), DateTypeConverter.toString(calendar.getTime())}));
    }

    public List<Category> getTopFrequentCategories() {
        return getTopFrequentCategories(5);
    }

    @Query("WITH RECURSIVE  category_levels(n, Level) AS (SELECT CategoryID, 0 AS Level FROM Category WHERE ParentCategoryCategoryID IS NULL UNION ALL SELECT CategoryID, category_levels.Level+1 FROM Category JOIN category_levels ON Category.ParentCategoryCategoryID=category_levels.n) select Level from category_levels where category_levels.n=:categoryId")
    public abstract int getLevel(int categoryId);
}
