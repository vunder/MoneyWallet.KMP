package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.lifecycle.LiveData;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Budget;

@Dao
public interface BudgetDao {

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    Budget get(int budgetId);

    @Query("SELECT * FROM Budget")
    List<Budget> getAll();

    @Query("SELECT * FROM Budget")
    LiveData<List<Budget>> getAllObservable();

}
