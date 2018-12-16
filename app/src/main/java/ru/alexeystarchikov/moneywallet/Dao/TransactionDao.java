package ru.alexeystarchikov.moneywallet.Dao;

import androidx.paging.DataSource;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.TypeConverters;
import androidx.room.Update;

import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.ReviewType;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Utils;
import ru.alexeystarchikov.moneywallet.helpers.ReviewHelper;

@Dao
public abstract class TransactionDao {

    @Insert
    public abstract long add(Transaction transaction);

    @Insert
    public abstract long add(TransactionLocation transactionLocation);

    @Insert
    public abstract long add(Split split);

    @Update
    public abstract void update(Transaction transaction);

    @Update
    public abstract void update(TransactionLocation transactionLocation);

    @Update
    public abstract void update(Split split);

    @androidx.room.Transaction
    public void removeTransaction(Transaction transaction) {
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = get(transaction.getOtherTransactionId());
            remove(otherTransaction);
        }
        remove(transaction);
    }

    @Delete
    abstract void remove(Transaction transaction);

    @Delete
    public abstract void remove(TransactionLocation transactionLocation);

    @Delete
    public abstract void remove(Split split);

    @Query("DELETE FROM \"Transaction\" WHERE TransactionID=:transactionId")
    public abstract void removeTransaction(int transactionId);

    @Query("DELETE FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    public abstract void removeSplits(int transactionId);

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    public abstract void removeLocation(int transactionId);

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountNoFilter(int accountId);

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId AND IsConfirmed=:state ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountNoFilter_Confirm(int accountId, boolean state);

    @Query("SELECT * FROM \"Transaction\" WHERE AccountAccountID=:accountId AND OtherTransactionTransactionID IS NULL ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountNoFilter_NoTransafers(int accountId);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE (\"Transaction\".AccountAccountID=:accountId) " +
            "AND (" +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +
            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountWithFilter(int accountId, String filter);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE (\"Transaction\".AccountAccountID=:accountId) " +
            "AND \"Transaction\".IsConfirmed=:state AND (" +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +
            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountWithFilter_Confirm(int accountId, String filter, boolean state);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE (\"Transaction\".AccountAccountID=:accountId) " +
            "AND \"Transaction\".OtherTransactionTransactionID IS NULL AND (" +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +
            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> getForAccountWithFilter_NoTransfers(int accountId, String filter);

    public DataSource.Factory<Integer, Transaction> getForAccount(int accountId, String filter, TransactionFilterModeEnum filterMode) {
        if (Utils.isEmpty(filter)) {
            switch (filterMode) {
                case None:
                default:
                    return getForAccountNoFilter(accountId);
                case NotConfirmedOnly:
                case ConfirmedOnly:
                    return getForAccountNoFilter_Confirm(accountId, filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                case ExcludeTransfers:
                    return getForAccountNoFilter_NoTransafers(accountId);
            }
        }
        switch (filterMode) {
            case None:
            default:
                return getForAccountWithFilter(accountId, '%' + filter + '%');
            case NotConfirmedOnly:
            case ConfirmedOnly:
                return getForAccountWithFilter_Confirm(accountId, '%' + filter + '%', filterMode == TransactionFilterModeEnum.ConfirmedOnly);
            case ExcludeTransfers:
                return getForAccountWithFilter_NoTransfers(accountId, '%' + filter + '%');
        }
    }

    @Query("SELECT COUNT(*) FROM \"Transaction\" WHERE AccountAccountID=:accountId")
    public abstract int getCountForAccount(int accountId);

    @Query("SELECT * FROM \"Transaction\" WHERE TransactionID=:id LIMIT 1")
    public abstract Transaction get(int id);

    public AccountType getTransactionAccountType(int transactionId) {
        int value = getTransactionAccountTypeValue(transactionId);
        return AccountType.fromInt(value);
    }

    @Query("SELECT Type FROM Account WHERE AccountID=:accountId LIMIT 1")
    abstract int getTransactionAccountTypeValue(int accountId);

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    public abstract TransactionLocation getLocation(int transactionId);

    @Query("SELECT count() > 0 FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    public abstract boolean hasSplits(int transactionId);

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    public abstract List<Split> getSplits(int transactionId);

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    public abstract Split getSplit(int splitId);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" LEFT JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=\"Transaction\".ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=\"Transaction\".CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=\"Transaction\".ProjectProjectID WHERE Date=:date AND Amount=:amount AND (:receiver IS NULL OR Receiver.Name=:receiver) AND (:category IS NULL OR Category.FullName=:category) AND (:project IS NULL OR Project.FullName=:project) AND Account.Name=:account LIMIT 1")
    public abstract Transaction find(String date, double amount, String account, String receiver, String category, String project);

    @Query("SELECT Number FROM \"Transaction\" WHERE (AccountAccountID=:accountId) AND Number ORDER BY Date DESC LIMIT 1")
    public abstract String getLatestNumber(int accountId);
    
    @Query("SELECT * FROM \"Transaction\" WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    public abstract Transaction getLatestTransactionForReceiver(int receiverId);

    @Query("SELECT count() > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    public abstract boolean hasLocation(int transactionId);

    @Query("SELECT count() > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    public abstract boolean hasImages(int transactionId);

    @Query("SELECT * FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    public abstract List<TransactionImage> getImages(int transactionId);

    @Query("SELECT * FROM \"Transaction\" ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsNoFilter();

    @Query("SELECT * FROM \"Transaction\" WHERE IsConfirmed=:state ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsNoFilter_Confirm(boolean state);

    @Query("SELECT * FROM \"Transaction\" WHERE OtherTransactionTransactionID IS NULL ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsNoFilter_NoTransfers();

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE " +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsWithFilter(String filter);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".IsConfirmed=:state AND (" +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ")" +
            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsWithFilter_Confirm(String filter, boolean state);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".OtherTransactionTransactionID IS NULL AND (" +
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ")" +
            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewTransactionsWithFilter_NoTransfers(String filter);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount>0 ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsNoFilter(String dateStart, String dateEnd);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount>0 AND IsConfirmed=:state ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsNoFilter_Confirm(String dateStart, String dateEnd, boolean state);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount>0 AND OtherTransactionTransactionID IS NULL ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsNoFilter_NoTransfers(String dateStart, String dateEnd);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount>0 " +
            "AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsWithFilter(String dateStart, String dateEnd, String filter);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount>0 " +
            "AND \"Transaction\".IsConfirmed=:state AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsWithFilter_Confirm(String dateStart, String dateEnd, String filter, boolean state);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount>0 " +
            "AND \"Transaction\".OtherTransactionTransactionID IS NULL AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewIncomeTransactionsWithFilter_NoTransfers(String dateStart, String dateEnd, String filter);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount<=0 ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsNoFilter(String dateStart, String dateEnd);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount<=0 AND IsConfirmed=:state ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsNoFilter_Confirm(String dateStart, String dateEnd, boolean state);

    @Query("SELECT * FROM \"Transaction\" WHERE Date>=:dateStart AND Date<:dateEnd AND Amount<=0 AND OtherTransactionTransactionID IS NULL ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsNoFilter_NoTransfers(String dateStart, String dateEnd);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount<=0 " +
            "AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsWithFilter(String dateStart, String dateEnd, String filter);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount<=0 " +
            "AND \"Transaction\".IsConfirmed=:state AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsWithFilter_Confirm(String dateStart, String dateEnd, String filter, boolean state);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" " +
            "LEFT JOIN Split ON \"Transaction\".TransactionID=Split.ParentTransactionTransactionID " +
            "LEFT JOIN Category ON \"Transaction\".CategoryCategoryID=Category.CategoryID " +
            "LEFT JOIN Project ON \"Transaction\".ProjectProjectID=Project.ProjectID " +
            "LEFT JOIN Receiver ON \"Transaction\".ReceiverReceiverID=Receiver.ReceiverID " +
            "LEFT JOIN Account ON \"Transaction\".AccountAccountID=Account.AccountID " +
            "LEFT JOIN \"Transaction\" AS OtherTransaction ON \"Transaction\".OtherTransactionTransactionID=OtherTransaction.TransactionID " +
            "LEFT JOIN Account AS OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID " +

            "LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID " +
            "LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID " +

            "WHERE \"Transaction\".Date>=:dateStart AND \"Transaction\".Date<:dateEnd AND \"Transaction\".Amount<=0 " +
            "AND \"Transaction\".OtherTransactionTransactionID IS NULL AND ("+
            "(\"Transaction\".Memo IS NOT NULL AND (\"Transaction\".Memo LIKE :filter)) " +
            "OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE :filter)) " +
            "OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE :filter)) " +
            "OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE :filter)) " +
            "OR (Account.Name IS NOT NULL AND (Account.Name LIKE :filter)) " +
            "OR (\"Transaction\".Number IS NOT NULL AND (\"Transaction\".Number LIKE :filter)) " +
            "OR (\"Transaction\".Contact IS NOT NULL AND (\"Transaction\".Contact LIKE :filter)) " +
            "OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE :filter)) " +

            "OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE :filter)) " +
            "OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE :filter)) " +
            "OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE :filter)) " +

            ") " +

            "GROUP BY \"Transaction\".TransactionID " +
            "ORDER BY Date DESC")
    abstract DataSource.Factory<Integer, Transaction> queryReviewExpenseTransactionsWithFilter_NoTransfers(String dateStart, String dateEnd, String filter);

    public DataSource.Factory<Integer, Transaction> getReviewTransactions(ReviewType reviewType, String filter, TransactionFilterModeEnum filterMode) {
        if (reviewType == ReviewType.Total) {
            if (Utils.isEmpty(filter)) {
                switch (filterMode) {
                    case None:
                    default:
                        return queryReviewTransactionsNoFilter();
                    case NotConfirmedOnly:
                    case ConfirmedOnly:
                        return queryReviewTransactionsNoFilter_Confirm(filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                    case ExcludeTransfers:
                        return queryReviewTransactionsNoFilter_NoTransfers();
                }
            }
            switch (filterMode) {
                case None:
                default:
                    return queryReviewTransactionsWithFilter('%' + filter + '%');
                case NotConfirmedOnly:
                case ConfirmedOnly:
                    return queryReviewTransactionsWithFilter_Confirm('%' + filter + '%', filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                case ExcludeTransfers:
                    return queryReviewTransactionsWithFilter_NoTransfers('%' + filter + '%');
            }
        }

        ReviewHelper reviewHelper = new ReviewHelper();
        Date dateStart, dateEnd;
        if (reviewType.isDay()) {
            dateStart = reviewHelper.getDayStart();
            dateEnd = reviewHelper.getDayEnd();
        } else if (reviewType.isWeek()) {
            dateStart = reviewHelper.getWeekStart();
            dateEnd = reviewHelper.getWeekEnd();
        } else {//if (reviewType.isMonth()) {
            dateStart = reviewHelper.getMonthStart();
            dateEnd = reviewHelper.getMonthEnd();
        }

        String startDate = DateTypeConverter.toString(dateStart);
        String endDate = DateTypeConverter.toString(dateEnd);

        if (reviewType.isIncome()) {
            if (Utils.isEmpty(filter)) {
                switch (filterMode) {
                    case None:
                    default:
                        return queryReviewIncomeTransactionsNoFilter(startDate, endDate);
                    case NotConfirmedOnly:
                    case ConfirmedOnly:
                        return queryReviewIncomeTransactionsNoFilter_Confirm(startDate, endDate, filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                    case ExcludeTransfers:
                        return queryReviewIncomeTransactionsNoFilter_NoTransfers(startDate, endDate);
                }
            }
            switch (filterMode) {
                case None:
                default:
                    return queryReviewIncomeTransactionsWithFilter(startDate, endDate, '%' + filter + '%');
                case NotConfirmedOnly:
                case ConfirmedOnly:
                    return queryReviewIncomeTransactionsWithFilter_Confirm(startDate, endDate, '%' + filter + '%', filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                case ExcludeTransfers:
                    return queryReviewIncomeTransactionsWithFilter_NoTransfers(startDate, endDate, '%' + filter + '%');
            }
        }
        if (Utils.isEmpty(filter)) {
            switch (filterMode) {
                case None:
                default:
                    return queryReviewExpenseTransactionsNoFilter(startDate, endDate);
                case NotConfirmedOnly:
                case ConfirmedOnly:
                    return queryReviewExpenseTransactionsNoFilter_Confirm(startDate, endDate, filterMode == TransactionFilterModeEnum.ConfirmedOnly);
                case ExcludeTransfers:
                    return queryReviewExpenseTransactionsNoFilter_NoTransfers(startDate, endDate);
            }
        }
        switch (filterMode) {
            case None:
            default:
                return queryReviewExpenseTransactionsWithFilter(startDate, endDate, '%' + filter + '%');
            case NotConfirmedOnly:
            case ConfirmedOnly:
                return queryReviewExpenseTransactionsWithFilter_Confirm(startDate, endDate, '%' + filter + '%', filterMode == TransactionFilterModeEnum.ConfirmedOnly);
            case ExcludeTransfers:
                return queryReviewExpenseTransactionsWithFilter_NoTransfers(startDate, endDate, '%' + filter + '%');
        }
    }

    @Query("SELECT count(*) > 0 FROM \"Transaction\"")
    public abstract boolean hasTransaction();

    @Query("SELECT min(Date) FROM \"Transaction\" LIMIT 1")
    @TypeConverters({ DateTypeConverter.class })
    public abstract Date getMinDate();

    @Query("SELECT max(Date) FROM \"Transaction\" LIMIT 1")
    @TypeConverters({ DateTypeConverter.class })
    public abstract Date getMaxDate();

    @Query("UPDATE \"Transaction\" SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=:receiverId")
    public abstract void resetReceiver(int receiverId);

    @Query("UPDATE \"Transaction\" SET ProjectProjectID=NULL WHERE ProjectProjectID=:projectId")
    public abstract void resetProject(int projectId);

    @Query("UPDATE Split SET ProjectProjectID=NULL WHERE ProjectProjectID=:projectId")
    public abstract void resetSplitsProject(int projectId);

    @Query("UPDATE \"Transaction\" SET ProjectProjectID=:newProjectId WHERE ProjectProjectID=:projectId")
    public abstract void updateProject(int projectId, int newProjectId);

    @Query("UPDATE Split SET ProjectProjectID=:newProjectId WHERE ProjectProjectID=:projectId")
    public abstract void updateSplitsProject(int projectId, int newProjectId);

}
