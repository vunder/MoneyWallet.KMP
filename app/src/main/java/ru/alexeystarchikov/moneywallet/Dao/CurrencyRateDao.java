package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Delete;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;
import android.arch.persistence.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface CurrencyRateDao {

    @Insert
    long[] addRange(List<CurrencyRate> rateList);

    @Insert
    long add(CurrencyRate rate);

    @Delete
    void remove(CurrencyRate rate);

    @Update
    void update(CurrencyRate rate);

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    List<CurrencyRate> getForCurrency(int currencyId);

    @Query("SELECT * FROM CurrencyRate")
    List<CurrencyRate> getAll();

}
