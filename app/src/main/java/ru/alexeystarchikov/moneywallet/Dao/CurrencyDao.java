package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.lifecycle.LiveData;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Delete;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;
import android.arch.persistence.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;

@Dao
public interface CurrencyDao {

    @Insert
    long add(Currency currency);

    @Insert
    long[] add(List<Currency> currencies);

    @Insert
    long add(CurrencyRate currencyRate);

    @Update
    void update(Currency currency);

    @Delete
    void remove(Currency currency);

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    void removeRates(int currencyId);

    @Query("SELECT * FROM Currency")
    List<Currency> getAll();

    @Query("SELECT * FROM Currency")
    LiveData<List<Currency>> observeAll();

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    Currency get(int id);

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    Currency getForAccount(int accountId);

    @Query("SELECT count() > 0 FROM Currency")
    boolean hasItems();

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    Currency getMainCurrency();

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    List<CurrencyRate> getRates(int currencyId);

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    CurrencyRate getRate(int currencyId);

}
