package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Delete;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface CurrencyRateDao {

    @Insert
    void addRange(List<CurrencyRate> rateList);

    @Insert
    void add(CurrencyRate rate);

    @Delete
    void remove(CurrencyRate rate);

    @Update
    void update(CurrencyRate rate);

}
