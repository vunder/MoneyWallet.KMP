package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Transaction;

/**
 * Created by alexe on 03.10.2017.
 */

@Dao
public interface TransactionDao {

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId")
    List<Transaction> getForAccount(int accountId);

    @Query("SELECT COUNT(*) FROM \"Transaction\" WHERE AccountAccountID=:accountId")
    int getCountForAccount(int accountId);

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId ORDER BY Date DESC LIMIT :take OFFSET :skip")
    List<Transaction> getForAccount(int accountId, int take, int skip);

    @Query("SELECT * FROM \"Transaction\" WHERE TransactionID=:id LIMIT 1")
    Transaction get(int id);

}
