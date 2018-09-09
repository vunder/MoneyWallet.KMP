package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.lifecycle.LiveData;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;
import android.arch.persistence.room.Update;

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

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    List<Category> all();

    @Query("SELECT * FROM Category WHERE IsIncome=1 ORDER BY IsIncome DESC, FullName")
    List<Category> allIncome();

    @Query("SELECT * FROM Category WHERE IsIncome=0 ORDER BY IsIncome DESC, FullName")
    List<Category> allExpense();

    @Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    LiveData<List<Category>> getAll();

    @Query("SELECT * FROM Category WHERE FullName LIKE '%' || :query || '%' ORDER BY IsIncome DESC, FullName")
    LiveData<List<Category>> getAll(String query);

    @Query("SELECT count() > 0 FROM Category")
    boolean hasItems();

    @Query("SELECT * FROM Category WHERE CategoryID=:id")
    Category get(int id);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID IS NULL AND Name LIKE '%' || :name || '%'")
    Category find(String name);

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:parentId AND Name LIKE '%' || :name || '%'")
    Category find(String name, int parentId);

}
