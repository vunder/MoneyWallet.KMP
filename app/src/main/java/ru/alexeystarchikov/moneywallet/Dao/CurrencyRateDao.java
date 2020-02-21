package ru.alexeystarchikov.moneywallet.Dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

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
    void  delete(List<CurrencyRate> rates);

    @Delete
    void remove(CurrencyRate rate);

    @Update
    void update(CurrencyRate rate);

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    List<CurrencyRate> getForCurrency(int currencyId);

    @Query("SELECT * FROM CurrencyRate")
    List<CurrencyRate> getAll();

    @Query("SELECT Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    double getRateForCurrency(int currencyId);

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    CurrencyRate getLatestCurrencyRate(int currencyId);
}
