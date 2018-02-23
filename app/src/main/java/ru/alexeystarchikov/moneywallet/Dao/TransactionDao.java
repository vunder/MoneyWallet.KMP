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
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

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

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" LEFT JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=\"Transaction\".ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=\"Transaction\".CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=\"Transaction\".ProjectProjectID WHERE Date=:date AND Amount=:amount AND (:receiver IS NULL OR Receiver.Name=:receiver) AND (:category IS NULL OR Category.FullName=:category) AND (:project IS NULL OR Project.FullName=:project) AND Account.Name=:account LIMIT 1")
    Transaction find(String date, double amount, String account, String receiver, String category, String project);

    @Query("SELECT Number FROM \"Transaction\" WHERE (AccountAccountID=:accountId) AND Number ORDER BY Date DESC LIMIT 1")
    String getLatestNumber(int accountId);
    
    @Query("SELECT * FROM \"Transaction\" WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    Transaction getLatestTransactionForReceiver(int receiverId);

    @Query("SELECT count() > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    boolean hasLocation(int transactionId);

    @Query("SELECT count() > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    boolean hasImages(int transactionId);

    @Query("SELECT * FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    List<TransactionImage> getImages(int transactionId);

}
