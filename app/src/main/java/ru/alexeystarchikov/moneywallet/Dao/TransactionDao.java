package ru.alexeystarchikov.moneywallet.Dao;

import android.text.TextUtils;

import androidx.lifecycle.LiveData;
import androidx.paging.DataSource;
import androidx.recyclerview.selection.Selection;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.RawQuery;
import androidx.room.TypeConverters;
import androidx.room.Update;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter;
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.models.ReviewType;
import ru.alexeystarchikov.moneywallet.models.Split;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.models.TransactionImage;
import ru.alexeystarchikov.moneywallet.models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.ReviewHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

@Dao
public abstract class TransactionDao {

    @Insert
    public abstract long add(Transaction transaction);

    @Insert
    public abstract long add(TransactionLocation transactionLocation);

    @Insert
    public abstract long add(Split split);

    @Insert
    public abstract long add(TransactionImage image);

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
            if (otherTransaction != null)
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

    @Delete
    public abstract void remove(TransactionImage image);

    @Query("DELETE FROM `Transaction` WHERE TransactionID=:transactionId")
    public abstract void removeTransaction(int transactionId);

    @Query("DELETE FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    public abstract void removeSplits(int transactionId);

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    public abstract void removeLocation(int transactionId);

    public DataSource.Factory<Integer, Transaction> getForAccount(int accountId, String filter, TransactionFilterModeEnum filterMode) {
        List<Object> parameters = new ArrayList<>();
        String sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters);
        SimpleSQLiteQuery query = new SimpleSQLiteQuery("SELECT `Transaction`.* FROM `Transaction` " + sqlBody + " ORDER BY Date DESC", parameters.toArray());
        return getTransactions(query);
    }

    public LiveData<BigDecimal> getSumForAccount(int accountId, String filter, TransactionFilterModeEnum filterMode) {
        List<Object> parameters = new ArrayList<>();
        String sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters);
        String sqlQuery = "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount FROM `Transaction`" + sqlBody + ")";
        return sumTransactionsLive(new SimpleSQLiteQuery(sqlQuery, parameters.toArray()));
    }

    private String getAccountBasicQuery(int accountId, String filter, TransactionFilterModeEnum filterMode, List<Object> parameters) {
        StringBuilder queryBuilder = new StringBuilder();
        StringBuilder conditionsBuilder = new StringBuilder("WHERE (`Transaction`.AccountAccountID=?)");
        parameters.add(accountId);
        if (filterMode == TransactionFilterModeEnum.ConfirmedOnly || filterMode == TransactionFilterModeEnum.NotConfirmedOnly) {
            conditionsBuilder.append(" AND (`Transaction`.IsConfirmed=?)");
            parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly);
        } else if (filterMode == TransactionFilterModeEnum.ExcludeTransfers) {
            conditionsBuilder.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        } else if (filterMode == TransactionFilterModeEnum.Incomes) {
            conditionsBuilder.append(" AND (`Transaction`.Amount>0)");
        } else if (filterMode == TransactionFilterModeEnum.Expenses) {
            conditionsBuilder.append(" AND (`Transaction`.Amount<=0)");
        }
        if (!StringUtils.isEmpty(filter)) {
            queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID");
            queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID");
            queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID");
            queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID");
            queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID");
            queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID");
            queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID");

            queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID");
            queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID");

            filter = filter.toLowerCase();
            DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.SHORT);
            Date date = null;
            try {
                date = dateFormat.parse(filter);
            } catch (ParseException ignored) {
            }
            BigDecimal amount = null;
            try {
                amount = BigDecimal.valueOf(Double.parseDouble(filter)).abs();
            } catch (NumberFormatException ignored) {
            }
            conditionsBuilder.append(" AND (");

            conditionsBuilder.append(" (`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Account.Name IS NOT NULL AND (Account.Name LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (`Transaction`.Number IS NOT NULL AND (`Transaction`.Number LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (`Transaction`.Contact IS NOT NULL AND (`Transaction`.Contact LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE ?))");
            parameters.add("%" + filter + "%");

            conditionsBuilder.append(" OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE ?))");
            parameters.add("%" + filter + "%");

            if (date != null) {
                conditionsBuilder.append(" OR (date(`Transaction`.Date)=date(?))");
                parameters.add(DateTypeConverter.toString(date));
            }
            if (amount != null) {
                conditionsBuilder.append(" OR ((abs(`Transaction`.Amount)>=?) AND (abs(`Transaction`.Amount)<=?))");
                parameters.add(amount.doubleValue() * 0.95);
                parameters.add(amount.doubleValue() * 1.05);
            }

            conditionsBuilder.append(" OR ((SELECT COUNT(*) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)");
            parameters.add("%" + filter + "%");

            conditionsBuilder.append(")");
        }

        if (!StringUtils.isEmpty(filter))
            conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID");
        
        return queryBuilder + " " + conditionsBuilder;
    }

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    public abstract Transaction get(int id);

    @Query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID=:id LIMIT 1")
    public abstract Transaction getOther(int id);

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

    @Query("SELECT `Transaction`.* FROM `Transaction` LEFT JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=`Transaction`.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=`Transaction`.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=`Transaction`.ProjectProjectID WHERE Date=:date AND Amount=:amount AND (:receiver IS NULL OR Receiver.Name=:receiver) AND (:category IS NULL OR Category.FullName=:category) AND (:project IS NULL OR Project.FullName=:project) AND Account.Name=:account LIMIT 1")
    public abstract Transaction find(String date, double amount, String account, String receiver, String category, String project);

    @Query("SELECT Number FROM `Transaction` WHERE (AccountAccountID=:accountId) AND Number ORDER BY Date DESC LIMIT 1")
    public abstract String getLatestNumber(int accountId);

    @Query("SELECT * FROM `Transaction` WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    public abstract Transaction getLatestTransactionForReceiver(int receiverId);

    @Query("SELECT count() > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    public abstract boolean hasLocation(int transactionId);

    @Query("SELECT count() > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    public abstract boolean hasImages(int transactionId);

    public DataSource.Factory<Integer, Transaction> getReviewTransactions(ReviewType reviewType, String filter, TransactionFilterModeEnum filterMode) {
        List<Object> parameters = new ArrayList<>();
        String sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters);
        SimpleSQLiteQuery query = new SimpleSQLiteQuery("SELECT `Transaction`.* FROM `Transaction` " + sqlBody + " ORDER BY Date DESC", parameters.toArray());
        return getTransactions(query);
    }

    public LiveData<BigDecimal> getReviewSum(ReviewType reviewType, String filter, TransactionFilterModeEnum filterMode) {
        List<Object> parameters = new ArrayList<>();
        String sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters);
        String sqlQuery = "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount * (" + SQLQueryHelper.getCurrencyRateStatementForCurrency("Account.CurrencyCurrencyID") + ") AS Amount FROM `Transaction` " + sqlBody + ")";
        return sumTransactionsLive(new SimpleSQLiteQuery(sqlQuery, parameters.toArray()));
    }

    private String getReviewBasicQuery(ReviewType reviewType, String filter, TransactionFilterModeEnum filterMode, List<Object> parameters) {
        StringBuilder queryBuilder = new StringBuilder();
        StringBuilder conditionsBuilder = new StringBuilder();
        if (filterMode == TransactionFilterModeEnum.ConfirmedOnly || filterMode == TransactionFilterModeEnum.NotConfirmedOnly) {
            conditionsBuilder.append("(`Transaction`.IsConfirmed=?)");
            parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly);
        } else if (filterMode == TransactionFilterModeEnum.ExcludeTransfers) {
            conditionsBuilder.append("(`Transaction`.OtherTransactionTransactionID IS NULL)");
        } else if (filterMode == TransactionFilterModeEnum.Incomes) {
            conditionsBuilder.append("(`Transaction`.Amount>0)");
        } else if (filterMode == TransactionFilterModeEnum.Expenses) {
            conditionsBuilder.append("(`Transaction`.Amount<=0)");
        }

        if (reviewType != ReviewType.Total) {
            if (conditionsBuilder.length() > 0)
                conditionsBuilder.append(" AND ");
            conditionsBuilder.append("((date(`Transaction`.Date)>=date(?)) AND (date(`Transaction`.Date)<date(?)))");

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
            parameters.add(DateTypeConverter.toString(dateStart));
            parameters.add(DateTypeConverter.toString(dateEnd));

            if (reviewType.isExpense())
                conditionsBuilder.append(" AND (`Transaction`.Amount<=0)");
            else
                conditionsBuilder.append(" AND (`Transaction`.Amount>0)");
        }

        queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID");

        if (!StringUtils.isEmpty(filter)) {
            queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID");
            queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID");
            queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID");
            queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID");
            queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID");
            queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID");

            queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID");
            queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID");

            filter = filter.toLowerCase();
            DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.SHORT);
            Date date = null;
            try {
                date = dateFormat.parse(filter);
            } catch (ParseException ignored) {
            }
            BigDecimal amount = null;
            try {
                amount = BigDecimal.valueOf(Double.parseDouble(filter)).abs();
            } catch (NumberFormatException ignored) {
            }

            if (conditionsBuilder.length() > 0)
                conditionsBuilder.append(" AND ");
            conditionsBuilder.append("(");

            conditionsBuilder.append(" (`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (Account.Name IS NOT NULL AND (Account.Name LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (`Transaction`.Number IS NOT NULL AND (`Transaction`.Number LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (`Transaction`.Contact IS NOT NULL AND (`Transaction`.Contact LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE ?))");
            parameters.add("%" + filter + "%");

            conditionsBuilder.append(" OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE ?))");
            parameters.add("%" + filter + "%");
            conditionsBuilder.append(" OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE ?))");
            parameters.add("%" + filter + "%");

            if (date != null) {
                conditionsBuilder.append(" OR (date(`Transaction`.Date)=date(?))");
                parameters.add(DateTypeConverter.toString(date));
            }
            if (amount != null) {
                conditionsBuilder.append(" OR ((abs(`Transaction`.Amount)>=?) AND (abs(`Transaction`.Amount)<=?))");
                parameters.add(amount.doubleValue() * 0.95);
                parameters.add(amount.doubleValue() * 1.05);
            }

            conditionsBuilder.append(" OR ((SELECT COUNT(*) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)");
            parameters.add("%" + filter + "%");

            conditionsBuilder.append(")");
        }
        if (conditionsBuilder.length() > 0)
            conditionsBuilder.insert(0, " WHERE ");
        
        if (!StringUtils.isEmpty(filter))
            conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID");

        return queryBuilder + " " + conditionsBuilder;
    }

    @Query("SELECT count(*) <= 0 FROM `Transaction`")
    public abstract boolean noTransactions();

    @Query("SELECT min(Date) FROM `Transaction` LIMIT 1")
    @TypeConverters({DateTypeConverter.class})
    public abstract Date getMinDate();

    @Query("SELECT max(Date) FROM `Transaction` LIMIT 1")
    @TypeConverters({DateTypeConverter.class})
    public abstract Date getMaxDate();

    @RawQuery(observedEntities = Transaction.class)
    public abstract DataSource.Factory<Integer, Transaction> getTransactions(SupportSQLiteQuery query);

    public BigDecimal sumTransactions(Selection<Long> ids) {
        String[] idStrings = new String[ids.size()];
        int i = 0;
        for (long id : ids) {
            idStrings[i++] = Long.toString(id);
        }
        String query = String.format(
                "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE `Transaction`.TransactionID IN (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                TextUtils.join(",", idStrings)
        );
        return sumTransactions(new SimpleSQLiteQuery(query));
    }

    public BigDecimal sumTransactionsForAccount(Selection<Long> ids) {
        String[] idStrings = new String[ids.size()];
        int i = 0;
        for (long id : ids) {
            idStrings[i++] = Long.toString(id);
        }
        String query = String.format(
                "SELECT total(Amount) FROM `Transaction` WHERE TransactionID IN (%s)",
                TextUtils.join(",", idStrings)
        );
        return sumTransactions(new SimpleSQLiteQuery(query));
    }

    @RawQuery
    @TypeConverters({BigDecimalTypeConverter.class})
    public abstract BigDecimal sumTransactions(SupportSQLiteQuery query);

    @RawQuery(observedEntities = Transaction.class)
    @TypeConverters({BigDecimalTypeConverter.class})
    public abstract LiveData<BigDecimal> sumTransactionsLive(SupportSQLiteQuery query);

    @Query("SELECT * FROM `Transaction` WHERE date(Date)=date(:date) ORDER BY Date")
    public abstract List<Transaction> getTransactions(String date);
}
