package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.paging.LivePagedListProvider;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Delete;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;
import android.arch.persistence.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

/**
 * Created by alexe on 03.10.2017.
 */

@Dao
public interface TransactionDao {

    @Insert
    long add(Transaction transaction);

    @Insert
    long add(TransactionLocation transactionLocation);

    @Insert
    long add(Split split);

    @Update
    void update(Transaction transaction);

    @Update
    void update(TransactionLocation transactionLocation);

    @Update
    void update(Split split);

    @Delete
    void remove(Transaction transaction);

    @Delete
    void remove(TransactionLocation transactionLocation);

    @Delete
    void remove(Split split);

    @Query("DELETE FROM \"Transaction\" WHERE TransactionID=:transactionId")
    void removeTransaction(int transactionId);

    @Query("DELETE FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    void removeSplits(int transactionId);

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    void removeLocation(int transactionId);

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId ORDER BY Date DESC")
    LivePagedListProvider<Integer, Transaction> getForAccount(int accountId);

    @Query("SELECT COUNT(*) FROM \"Transaction\" WHERE AccountAccountID=:accountId")
    int getCountForAccount(int accountId);

    @Query("SELECT * FROM \"Transaction\" WHERE TransactionID=:id LIMIT 1")
    Transaction get(int id);

    @Query("SELECT Account.Type FROM \"Transaction\" INNER JOIN Account ON Account.AccountID = \"Transaction\".AccountAccountID  WHERE TransactionID=:transactionId LIMIT 1")
    int getTransactionAccountType(int transactionId);

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    TransactionLocation getLocation(int transactionId);

    @Query("SELECT count() > 0 FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    boolean hasSplits(int transactionId);

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    List<Split> getSplits(int transactionId);

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    Split getSplit(int splitId);

}
