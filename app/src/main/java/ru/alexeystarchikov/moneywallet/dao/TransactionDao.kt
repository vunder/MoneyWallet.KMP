package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.DataSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionWithLocation
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import java.math.BigDecimal
import java.text.DateFormat
import java.text.ParseException
import java.util.Date
import java.util.Locale
import java.util.UUID

@Dao
abstract class TransactionDao {
    fun add(transaction: Transaction) {
        transaction.id = UUID.randomUUID()
        addTransaction(transaction)
    }

    fun add(transactionLocation: TransactionLocation) {
        transactionLocation.id = UUID.randomUUID()
        addTransactionLocation(transactionLocation)
    }

    fun add(split: Split) {
        split.id = UUID.randomUUID()
        addSplit(split)
    }

    fun add(image: TransactionImage) {
        image.id = UUID.randomUUID()
        addImage(image)
    }

    @Insert
    protected abstract fun addTransaction(transaction: Transaction)

    @Insert
    protected abstract fun addTransactionLocation(transactionLocation: TransactionLocation)

    @Insert
    protected abstract fun addSplit(split: Split)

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
    abstract fun removeTransaction(transactionId: UUID)

    @Query("DELETE FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun removeSplits(transactionId: UUID)

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun removeLocation(transactionId: UUID)

    fun getForAccount(
        accountId: UUID,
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

    fun getForAccount1(
        accountId: UUID,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): DataSource.Factory<Int, TransactionDetails> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters)

        val query = SimpleSQLiteQuery("""
    WITH
        TrdIds AS (SELECT DISTINCT TransactionID FROM (SELECT `Transaction`.* FROM `Transaction` $sqlBody ORDER BY Date DESC)),
        TrnTags AS (SELECT tt.TransactionId, t.Name FROM TagTransaction tt JOIN Tags t ON t.Id=tt.TagId WHERE tt.TransactionID IN TrdIds)

    SELECT
    	t.*,
        EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits,
        (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation,
        EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages,
        Account.Name AS AccountName,
        Account.Type AS AccountType,
        Account.CurrencyCurrencyID AS AccountCurrencyID,
        Receiver.Name AS ReceiverName,
        Category.FullName AS CategoryName,
        Project.FullName AS ProjectName,
        OtherAccount.Name AS OtherAccountName,
        OtherAccount.Type AS OtherAccountType,
        (SELECT group_concat(Name,'|') FROM TrnTags WHERE TrnTags.TransactionID=t.TransactionID) AS Tags
    FROM `Transaction` t
    JOIN TrdIds ON TrdIds.TransactionID=t.TransactionID
    LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID
    JOIN Account ON Account.AccountID=t.AccountAccountID
    LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
    LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
    LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
    LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
    LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
    ORDER BY t.Date DESC
            """,
            parameters.toTypedArray()
        )

        return getTransactionsDetails(query)
    }

    fun getSumForAccount(
        accountId: UUID,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): Flow<BigDecimal> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount FROM `Transaction` $sqlBody)"
        return sumTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    fun getCountForAccount(
        accountId: UUID,
        filter: String,
        filterMode: TransactionFilterModeEnum
    ): Flow<Int> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getAccountBasicQuery(accountId, filter, filterMode, parameters)
        val sqlQuery =
            "SELECT COUNT(TransactionID) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
        return countTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    private fun getAccountBasicQuery(
        accountId: UUID,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        parameters: MutableList<Any>
    ): String {
        val filterValue = filter.lowercase(Locale.getDefault())
        val queryBuilder = StringBuilder()
        val conditionsBuilder = StringBuilder("WHERE (`Transaction`.AccountAccountID=?)")
        parameters.add(accountId.asString())
        when (filterMode) {
            TransactionFilterModeEnum.ConfirmedOnly, TransactionFilterModeEnum.NotConfirmedOnly -> {
                conditionsBuilder.append(" AND (`Transaction`.IsConfirmed=?)")
                parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly)
            }

            TransactionFilterModeEnum.ExcludeTransfers -> {
                conditionsBuilder.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            }

            TransactionFilterModeEnum.TransfersOnly -> {
                conditionsBuilder.append(" AND (`Transaction`.OtherTransactionTransactionID IS NOT NULL)")
            }

            TransactionFilterModeEnum.Incomes -> {
                conditionsBuilder.append(" AND (`Transaction`.Amount>0)")
            }

            TransactionFilterModeEnum.Expenses -> {
                conditionsBuilder.append(" AND (`Transaction`.Amount<=0)")
            }

            else -> {}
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
    abstract operator fun get(id: UUID): Transaction?

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    abstract operator fun get(id: String): Transaction?

    @Query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID=:id LIMIT 1")
    abstract fun getOther(id: UUID): Transaction?

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun getLocation(transactionId: UUID): TransactionLocation?

    @Query("SELECT EXISTS(SELECT SplitID FROM Split WHERE ParentTransactionTransactionID=:transactionId)")
    abstract fun hasSplits(transactionId: UUID): Boolean

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun getSplits(transactionId: UUID): MutableList<Split>

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    abstract fun getSplit(splitId: UUID): Split?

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
    abstract fun getLatestNumber(accountId: UUID): String?

    @Query("SELECT * FROM `Transaction` WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    abstract fun getLatestTransactionForReceiver(receiverId: UUID): Transaction?

    @Query("SELECT count() > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun hasLocation(transactionId: UUID): Boolean

    @Query("SELECT count() > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    abstract fun hasImages(transactionId: UUID): Boolean

    fun getReviewTransactions(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): DataSource.Factory<Int, TransactionDetails> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters, startMonth)
        val query = SimpleSQLiteQuery("""
    WITH
        TrdIds AS (SELECT DISTINCT TransactionID FROM (SELECT `Transaction`.* FROM `Transaction` $sqlBody ORDER BY Date DESC)),
        TrnTags AS (SELECT tt.TransactionId, t.Name FROM TagTransaction tt JOIN Tags t ON t.Id=tt.TagId WHERE tt.TransactionID IN TrdIds)

    SELECT
    	t.*,
        EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits,
        (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation,
        EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages,
        Account.Name AS AccountName,
        Account.Type AS AccountType,
        Account.CurrencyCurrencyID AS AccountCurrencyID,
        Receiver.Name AS ReceiverName,
        Category.FullName AS CategoryName,
        Project.FullName AS ProjectName,
        OtherAccount.Name AS OtherAccountName,
        OtherAccount.Type AS OtherAccountType,
        (SELECT group_concat(Name,'|') FROM TrnTags WHERE TrnTags.TransactionID=t.TransactionID) AS Tags
    FROM `Transaction` t
    JOIN TrdIds ON TrdIds.TransactionID=t.TransactionID
    LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID
    JOIN Account ON Account.AccountID=t.AccountAccountID
    LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
    LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
    LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
    LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
    LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
    ORDER BY t.Date DESC
            """,
            parameters.toTypedArray()
        )

        return getTransactionsDetails(query)
    }

    fun getReviewSum(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): Flow<BigDecimal> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters, startMonth)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount * (" + getCurrencyRateStatementForCurrency(
                "Account.CurrencyCurrencyID"
            ) + ") AS Amount FROM `Transaction` " + sqlBody + ")"
        return sumTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    fun getReviewCount(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): Flow<Int> {
        val parameters: MutableList<Any> = ArrayList()
        val sqlBody = getReviewBasicQuery(reviewType, filter, filterMode, parameters, startMonth)
        val sqlQuery =
            "SELECT COUNT(TransactionID) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
        return countTransactionsLive(SimpleSQLiteQuery(sqlQuery, parameters.toTypedArray()))
    }

    private fun getReviewBasicQuery(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        parameters: MutableList<Any>,
        startMonth: Int
    ): String {
        val filterValue = filter.lowercase(Locale.getDefault())
        val queryBuilder = StringBuilder()
        val conditionsBuilder = StringBuilder()
        when (filterMode) {
            TransactionFilterModeEnum.ConfirmedOnly, TransactionFilterModeEnum.NotConfirmedOnly -> {
                conditionsBuilder.append("(`Transaction`.IsConfirmed=?)")
                parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly)
            }

            TransactionFilterModeEnum.ExcludeTransfers -> {
                conditionsBuilder.append("(`Transaction`.OtherTransactionTransactionID IS NULL)")
            }

            TransactionFilterModeEnum.TransfersOnly -> {
                conditionsBuilder.append("(`Transaction`.OtherTransactionTransactionID IS NOT NULL)")
            }

            TransactionFilterModeEnum.Incomes -> {
                conditionsBuilder.append("(`Transaction`.Amount>0)")
            }

            TransactionFilterModeEnum.Expenses -> {
                conditionsBuilder.append("(`Transaction`.Amount<=0)")
            }

            else -> {}
        }
        if (reviewType !== ReviewType.Total) {
            if (conditionsBuilder.isNotEmpty()) conditionsBuilder.append(" AND ")
            conditionsBuilder.append("((date(`Transaction`.Date)>=date(?)) AND (date(`Transaction`.Date)<date(?)))")
            val reviewHelper = DashboardHelper(startMonth)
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

                reviewType.isYear -> {
                    dateStart = reviewHelper.yearStart!!
                    dateEnd = reviewHelper.yearEnd!!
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

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT min(Date) FROM `Transaction` LIMIT 1")
    abstract fun minDate(): Date?

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT max(Date) FROM `Transaction` LIMIT 1")
    abstract fun maxDate(): Date?

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun getTransactions(query: SupportSQLiteQuery): DataSource.Factory<Int, Transaction>

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun getTransactionsFlow(query: SupportSQLiteQuery): Flow<List<Transaction>>

    fun sumTransactions(ids: Iterable<UUID>): BigDecimal {
        val query = String.format(
            "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE `Transaction`.TransactionID IN (%s)",
            currencyRateStatement,
            ids.joinToString(",") { "'${it.asString()}'" }
        )
        return sumTransactions(SimpleSQLiteQuery(query))
    }

    fun sumTransactionsForAccount(ids: Iterable<UUID>): BigDecimal {
        val query = String.format(
            "SELECT total(Amount) FROM `Transaction` WHERE TransactionID IN (%s)",
            ids.joinToString(",") { "'${it.asString()}'" }
        )
        return sumTransactions(SimpleSQLiteQuery(query))
    }

    @RawQuery
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun sumTransactions(query: SupportSQLiteQuery): BigDecimal

    @RawQuery(observedEntities = [Transaction::class])
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun sumTransactionsLive(query: SupportSQLiteQuery): Flow<BigDecimal>

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun countTransactionsLive(query: SupportSQLiteQuery): Flow<Int>

    @Query("SELECT * FROM `Transaction` WHERE date(Date)=date(:date) ORDER BY Date")
    abstract fun getTransactions(date: String?): List<Transaction>

    @RawQuery(observedEntities = [TransactionWithLocation::class])
    abstract fun getList(query: SupportSQLiteQuery): Flow<List<TransactionWithLocation>>

    @androidx.room.Transaction
    @TypeConverters(DateTypeConverter::class)
    @Query("""
SELECT
    t.*,
    EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits,
    (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation,
    EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    Receiver.Name AS ReceiverName,
    Category.FullName AS CategoryName,
    Project.FullName AS ProjectName,
    OtherAccount.Name AS OtherAccountName,
    OtherAccount.Type AS OtherAccountType,
    (SELECT group_concat(Tags.Name,'|') FROM TagTransaction JOIN Tags ON Tags.Id=TagTransaction.TagId WHERE TagTransaction.TransactionID=t.TransactionID) AS Tags
FROM `Transaction` t
LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID
JOIN Account ON Account.AccountID=t.AccountAccountID
LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
WHERE
    date(t.Date)=date(:date)
ORDER BY t.Date
""")
    abstract fun getTransactionsDetails(date: Date): Flow<List<TransactionDetails>>

    @RawQuery(observedEntities = [TransactionDetails::class])
    abstract fun getTransactionsDetails(query: SupportSQLiteQuery): DataSource.Factory<Int, TransactionDetails>

    @RawQuery(observedEntities = [TransactionDetails::class])
    abstract fun getTransactionsDetailsList(query: SupportSQLiteQuery): Flow<List<TransactionDetails>>
}
