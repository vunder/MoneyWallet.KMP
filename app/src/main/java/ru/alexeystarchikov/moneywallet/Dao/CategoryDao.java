package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.RawQuery;
import androidx.room.Update;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Category;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface CategoryDao {

    @Insert
    long add(Category category);

    @Insert
    long[] add(List<Category> categories);

    @Update
    void update(Category category);

    @Update
    void update(List<Category> categories);

    @Delete
    void delete(Category category);

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    List<Category> all();

    @Query("SELECT * FROM Category WHERE IsIncome=1 ORDER BY FullName")
    List<Category> allIncome();

    @Query("SELECT * FROM Category WHERE IsIncome=0 ORDER BY FullName")
    List<Category> allExpense();

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    LiveData<List<Category>> getAll();

    @Query("SELECT * FROM Category WHERE FullName LIKE '%' || :query || '%' ORDER BY IsIncome DESC, FullName")
    LiveData<List<Category>> getAll(String query);

    @Query("SELECT count() > 0 FROM Category")
    Boolean hasItems();

    @Query("SELECT count() > 0 FROM Category")
    boolean hasAny();

    @Query("SELECT * FROM Category WHERE CategoryID=:id")
    Category get(int id);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID IS NULL AND Name LIKE '%' || :name || '%'")
    Category find(String name);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:parentId AND Name LIKE '%' || :name || '%'")
    Category find(String name, int parentId);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:categoryId ORDER BY Name")
    List<Category> getSubcategories(int categoryId);

    @RawQuery(observedEntities = Category.class)
    List<Category> query(SupportSQLiteQuery query);
}
