package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Category;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface CategoryDao {

    @Insert
    void add(Category category);

    @Query("SELECT * FROM Category")
    List<Category> getAll();

}
