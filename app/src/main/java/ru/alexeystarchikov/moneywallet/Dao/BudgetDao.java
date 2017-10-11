package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Budget;

/**
 * Created by alexe on 11.10.2017.
 */

@Dao
public interface BudgetDao {

    @Query("SELECT * FROM Budget")
    List<Budget> getAll();

}
