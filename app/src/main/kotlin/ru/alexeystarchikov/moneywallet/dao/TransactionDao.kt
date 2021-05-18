package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.paging.DataSource
import androidx.recyclerview.selection.Selection
import androidx.room.*
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.text.DateFormat
import java.text.ParseException
import java.util.*

@Dao
abstract class TransactionDao {
    fun add(transaction: Transaction): Int {
        transaction.id = lastTransactionId() + 1
        addTransaction(transaction)
        return transaction.id
    }

    fun add(transactionLocation: TransactionLocation): Int {
        transactionLocation.id = lastTransactionLocationId() + 1
        addTransactionLocation(transactionLocation)
        return transactionLocation.id
    }

    fun add(split: Split): Int {
        split.id = lastSplitId() + 1
        addSplit(split)
        return split.id
    }

    fun add(image: TransactionImage): Int {
        image.id = lastTransactionImageId() + 1
        addImage(image)
        return image.id
    }

    @Query("SELECT TransactionID from `Transaction` ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTransactionId(): Int

    @Insert
    protected abstract fun addTransaction(transaction: Transaction)

    @Query("SELECT TransactionLocationID from TransactionLocation ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTransactionLocationId(): Int

    @Insert
    protected abstract fun addTransactionLocation(transactionLocation: TransactionLocation)

    @Query("SELECT SplitID from Split ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastSplitId(): Int

    @Insert
    protected abstract fun addSplit(split: Split)

    @Query("SELECT TransactionImageID from TransactionImage ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTransactionImageId(): Int

    @Insert
    protected abstract fun addImage(image: TransactionImage)

    @Update
    abstract fun update(transaction: Transaction)

    @Update
    abstract fun update(transactionLocation: TransactionLocation)

    @Update
    abstract fun update(split: Split)

    @androidx.room.Transaction
    open fun removeTransaction(transaction: Transaction) {
        if (transaction.otherTransactionId != null) {
            val otherTransaction = get(transaction.otherTransactionId!!)
            otherTransaction?.let { remove(it) }
        }
        remove(transaction)
    }

    @Delete
    abstract fun remove(transaction: Transaction)

    @Delete
    abstract fun remove(transactionLocation: TransactionLocation)

    @Delete
    abstract fun remove(split: Split)

    @Delete
    abstract fun remove(image: TransactionImage)

    @Query("DELETE FROM `Transaction` WHERE TransactionID=:transactionId")
    abstract fun removeTransaction(transactionId: Int)

    @Query("DELETE FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun removeSplits(transactionId: Int)

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun removeLocation(transactionId: Int)
    fun getForAccount(
        accountId: Int,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): DataSource.Factory<Int, Transaction> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters)
        val query = SimpleSQLiteQuery(
            "SELECT `Transaction`.* FROM `Transaction` $sqlBody ORDER BY Date DESC",
            parameters.toTypedArray()
        )
        return getTransactions(query)
    }

    fun getSumForAccount(
        accountId: Int,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): LiveData<BigDecimal> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount FROM `Transaction`$sqlBody)"
        return sumTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    private fun getAccountBasicQuery(
        accountId: Int,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        parameters: MutableList<Any>
    ): String {
        val filterValue = filter.lowercase(Locale.getDefault())
        val queryBuilder = StringBuilder()
        val conditionsBuilder = StringBuilder("WHERE (`Transaction`.AccountAccountID=?)")
        parameters.add(accountId)
        if (filterMode == TransactionFilterModeEnum.ConfirmedOnly || filterMode == TransactionFilterModeEnum.NotConfirmedOnly) {
            conditionsBuilder.append(" AND (`Transaction`.IsConfirmed=?)")
            parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly)
        } else if (filterMode == TransactionFilterModeEnum.ExcludeTransfers) {
            conditionsBuilder.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        } else if (filterMode == TransactionFilterModeEnum.Incomes) {
            conditionsBuilder.append(" AND (`Transaction`.Amount>0)")
        } else if (filterMode == TransactionFilterModeEnum.Expenses) {
            conditionsBuilder.append(" AND (`Transaction`.Amount<=0)")
        }
        if (filterValue.isNotBlank()) {
            queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID")
            queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID")
            queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID")
            queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID")
            queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID")
            queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID")
            queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID")
            queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID")
            queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID")
            val dateFormat = DateFormat.getDateInstance(DateFormat.SHORT)
            var date: Date? = null
            try {
                date = dateFormat.parse(filterValue)
            } catch (ignored: ParseException) {
            }
            var amount: BigDecimal? = null
            try {
                amount = BigDecimal.valueOf(filterValue.toDouble()).abs()
            } catch (ignored: NumberFormatException) {
            }
            conditionsBuilder.append(" AND (")
            conditionsBuilder.append(" (`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Account.Name IS NOT NULL AND (Account.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (`Transaction`.Number IS NOT NULL AND (`Transaction`.Number LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (`Transaction`.Contact IS NOT NULL AND (`Transaction`.Contact LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            if (date != null) {
                conditionsBuilder.append(" OR (date(`Transaction`.Date)=date(?))")
                parameters.add(DateTypeConverter.toString(date))
            }
            if (amount != null) {
                conditionsBuilder.append(" OR ((abs(`Transaction`.Amount)>=?) AND (abs(`Transaction`.Amount)<=?))")
                parameters.add(amount.toDouble() * 0.95)
                parameters.add(amount.toDouble() * 1.05)
            }
            conditionsBuilder.append(" OR ((SELECT COUNT(*) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(")")
        }
        if (filterValue.isNotBlank()) conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID")
        return "$queryBuilder $conditionsBuilder"
    }

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    abstract operator fun get(id: Int): Transaction?

    @Query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID=:id LIMIT 1")
    abstract fun getOther(id: Int): Transaction?
    fun getTransactionAccountType(transactionId: Int): AccountType {
        val value = getTransactionAccountTypeValue(transactionId)
        return AccountType.fromInt(value)
    }

    @Query("SELECT Type FROM Account WHERE AccountID=:accountId LIMIT 1")
    abstract fun getTransactionAccountTypeValue(accountId: Int): Int

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun getLocation(transactionId: Int): TransactionLocation?

    @Query("SELECT EXISTS(SELECT SplitID FROM Split WHERE ParentTransactionTransactionID=:transactionId)")
    abstract fun hasSplits(transactionId: Int): Boolean

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun getSplits(transactionId: Int): MutableList<Split>

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    abstract fun getSplit(splitId: Int): Split?

    @Query("SELECT `Transaction`.* FROM `Transaction` LEFT JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=`Transaction`.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=`Transaction`.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=`Transaction`.ProjectProjectID WHERE Date=:date AND Amount=:amount AND (:receiver IS NULL OR Receiver.Name=:receiver) AND (:category IS NULL OR Category.FullName=:category) AND (:project IS NULL OR Project.FullName=:project) AND Account.Name=:account LIMIT 1")
    abstract fun find(
        date: String?,
        amount: Double,
        account: String?,
        receiver: String?,
        category: String?,
        project: String?
    ): Transaction?

    @Query("SELECT Number FROM `Transaction` WHERE (AccountAccountID=:accountId) AND Number ORDER BY Date DESC LIMIT 1")
    abstract fun getLatestNumber(accountId: Int): String?

    @Query("SELECT * FROM `Transaction` WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    abstract fun getLatestTransactionForReceiver(receiverId: Int): Transaction?

    @Query("SELECT count() > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun hasLocation(transactionId: Int): Boolean

    @Query("SELECT count() > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun hasImages(transactionId: Int): Boolean
    fun getReviewTransactions(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): DataSource.Factory<Int, Transaction> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters)
        val query = SimpleSQLiteQuery(
            "SELECT `Transaction`.* FROM `Transaction` $sqlBody ORDER BY Date DESC",
            parameters.toTypedArray()
        )
        return getTransactions(query)
    }

    fun getReviewSum(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): LiveData<BigDecimal> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount * (" + getCurrencyRateStatementForCurrency(
                "Account.CurrencyCurrencyID"
            ) + ") AS Amount FROM `Transaction` " + sqlBody + ")"
        return sumTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    private fun getReviewBasicQuery(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        parameters: MutableList<Any>
    ): String {
        val filterValue = filter.lowercase(Locale.getDefault())
        val queryBuilder = StringBuilder()
        val conditionsBuilder = StringBuilder()
        if (filterMode == TransactionFilterModeEnum.ConfirmedOnly || filterMode == TransactionFilterModeEnum.NotConfirmedOnly) {
            conditionsBuilder.append("(`Transaction`.IsConfirmed=?)")
            parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly)
        } else if (filterMode == TransactionFilterModeEnum.ExcludeTransfers) {
            conditionsBuilder.append("(`Transaction`.OtherTransactionTransactionID IS NULL)")
        } else if (filterMode == TransactionFilterModeEnum.Incomes) {
            conditionsBuilder.append("(`Transaction`.Amount>0)")
        } else if (filterMode == TransactionFilterModeEnum.Expenses) {
            conditionsBuilder.append("(`Transaction`.Amount<=0)")
        }
        if (reviewType !== ReviewType.Total) {
            if (conditionsBuilder.isNotEmpty()) conditionsBuilder.append(" AND ")
            conditionsBuilder.append("((date(`Transaction`.Date)>=date(?)) AND (date(`Transaction`.Date)<date(?)))")
            val reviewHelper = DashboardHelper()
            val dateStart: Date
            val dateEnd: Date
            when {
                reviewType.isDay -> {
                    dateStart = reviewHelper.dayStart!!
                    dateEnd = reviewHelper.dayEnd!!
                }
                reviewType.isWeek -> {
                    dateStart = reviewHelper.weekStart!!
                    dateEnd = reviewHelper.weekEnd!!
                }
                else -> { //if (reviewType.isMonth()) {
                    dateStart = reviewHelper.monthStart!!
                    dateEnd = reviewHelper.monthEnd!!
                }
            }
            parameters.add(DateTypeConverter.toString(dateStart))
            parameters.add(DateTypeConverter.toString(dateEnd))
            if (reviewType.isExpense) conditionsBuilder.append(" AND (`Transaction`.Amount<=0)") else conditionsBuilder.append(
                " AND (`Transaction`.Amount>0)"
            )
        }
        queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID")
        if (filterValue.isNotBlank()) {
            queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID")
            queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID")
            queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID")
            queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID")
            queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID")
            queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID")
            queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID")
            queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID")
            val dateFormat = DateFormat.getDateInstance(DateFormat.SHORT)
            var date: Date? = null
            try {
                date = dateFormat.parse(filterValue)
            } catch (ignored: ParseException) {
            }
            var amount: BigDecimal? = null
            try {
                amount = BigDecimal.valueOf(filterValue.toDouble()).abs()
            } catch (ignored: NumberFormatException) {
            }
            if (conditionsBuilder.isNotEmpty()) conditionsBuilder.append(" AND ")
            conditionsBuilder.append("(")
            conditionsBuilder.append(" (`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Account.Name IS NOT NULL AND (Account.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (`Transaction`.Number IS NOT NULL AND (`Transaction`.Number LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (`Transaction`.Contact IS NOT NULL AND (`Transaction`.Contact LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (Split.Memo IS NOT NULL AND (Split.Memo LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(" OR (SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE ?))")
            parameters.add("%$filterValue%")
            if (date != null) {
                conditionsBuilder.append(" OR (date(`Transaction`.Date)=date(?))")
                parameters.add(DateTypeConverter.toString(date))
            }
            if (amount != null) {
                conditionsBuilder.append(" OR ((abs(`Transaction`.Amount)>=?) AND (abs(`Transaction`.Amount)<=?))")
                parameters.add(amount.toDouble() * 0.95)
                parameters.add(amount.toDouble() * 1.05)
            }
            conditionsBuilder.append(" OR ((SELECT COUNT(*) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(")")
        }
        if (conditionsBuilder.isNotEmpty()) conditionsBuilder.insert(0, " WHERE ")
        if (filterValue.isNotBlank()) conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID")
        return "$queryBuilder $conditionsBuilder"
    }

    @Query("SELECT count(*) <= 0 FROM `Transaction`")
    abstract fun noTransactions(): Boolean

    @get:TypeConverters(DateTypeConverter::class)
    @get:Query("SELECT min(Date) FROM `Transaction` LIMIT 1")
    abstract val minDate: Date?

    @get:TypeConverters(DateTypeConverter::class)
    @get:Query("SELECT max(Date) FROM `Transaction` LIMIT 1")
    abstract val maxDate: Date?

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun getTransactions(query: SupportSQLiteQuery): DataSource.Factory<Int, Transaction>
    fun sumTransactions(ids: Selection<Long>): BigDecimal {
        val query = String.format(
            "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE `Transaction`.TransactionID IN (%s)",
            currencyRateStatement,
            ids.joinToString(",") { it.toString() }
        )
        return sumTransactions(SimpleSQLiteQuery(query))
    }

    fun sumTransactionsForAccount(ids: Selection<Long>): BigDecimal {
        val query = String.format(
            "SELECT total(Amount) FROM `Transaction` WHERE TransactionID IN (%s)",
            ids.joinToString(",") { it.toString() }
        )
        return sumTransactions(SimpleSQLiteQuery(query))
    }

    @RawQuery
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun sumTransactions(query: SupportSQLiteQuery): BigDecimal

    @RawQuery(observedEntities = [Transaction::class])
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun sumTransactionsLive(query: SupportSQLiteQuery): LiveData<BigDecimal>

    @Query("SELECT * FROM `Transaction` WHERE date(Date)=date(:date) ORDER BY Date")
    abstract fun getTransactions(date: String?): List<Transaction>
}
