package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;

import ru.alexeystarchikov.moneywallet.Models.Category;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface CategoryDao {

    @Insert
    void add(Category category);

}
