package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;

/**
 * Created by alexe on 25.09.2017.
 */

@Dao
public interface CurrencyDao {

    @Insert
    void add(Currency currency);

    @Insert
    void add(List<Currency> currencies);

    @Query("SELECT * FROM Currency")
    List<Currency> getAll();

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    Currency get(int id);

    @Query("SELECT count() > 0 FROM Currency")
    boolean hasItems();

    @Query("SELECt * FROM Currency WHERE IsMain=1 LIMIT 1")
    Currency getMainCurrency();

}
