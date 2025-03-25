package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionWithLocation
import ru.alexeystarchikov.moneywallet.dataExport.domain.ExportModel
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toLocalDateTime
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
import java.util.Locale
import kotlin.uuid.Uuid

@Dao
abstract class TransactionDao {
    suspend fun add(transaction: Transaction) {
        transaction.id = Uuid.new()
        addTransaction(transaction)
    }

    suspend fun add(transactionLocation: TransactionLocation) {
        transactionLocation.id = Uuid.new()
        addTransactionLocation(transactionLocation)
    }

    suspend fun add(split: Split) {
        split.id = Uuid.new()
        addSplit(split)
    }

    suspend fun add(image: TransactionImage) {
        image.id = Uuid.new()
        addImage(image)
    }

    @Insert
    protected abstract suspend fun addTransaction(transaction: Transaction)

    @Insert
    protected abstract suspend fun addTransactionLocation(transactionLocation: TransactionLocation)

    @Insert
    protected abstract suspend fun addSplit(split: Split)

    @Insert
    protected abstract suspend fun addImage(image: TransactionImage)

    @Update
    abstract suspend fun update(transaction: Transaction)

    @Update
    abstract suspend fun update(transactionLocation: TransactionLocation)

    @Update
    abstract suspend fun update(split: Split)

    @androidx.room.Transaction
    open suspend fun removeTransaction(transaction: Transaction) {
        if (transaction.otherTransactionId != null) {
            val otherTransaction = get(transaction.otherTransactionId!!)
            otherTransaction?.let { remove(it) }
        }
        remove(transaction)
    }

    @Delete
    abstract suspend fun remove(transaction: Transaction)

    @Delete
    abstract suspend fun remove(transactionLocation: TransactionLocation)

    @Delete
    abstract suspend fun remove(split: Split)

    @Delete
    abstract suspend fun remove(image: TransactionImage)

    @Query("DELETE FROM `TransactionImage` WHERE TransactionImageID=:imageId")
    abstract suspend fun removeImage(imageId: Uuid)

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun removeLocation(transactionId: Uuid)

    fun getForAccount(
        accountId: Uuid,
        filters: List<TransactionFilter>
    ): PagingSource<Int, TransactionDetails> {
        val parameters = SqlParameters()
        val sqlBody = getAccountBasicQuery(accountId, filters, parameters)
        return getTransactionsDetails(
            createTransactionsDetailsQuery(
                "SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody",
                parameters
            )
        )
    }

    fun getSumForAccount(
        accountId: Uuid,
        filters: List<TransactionFilter>
    ): Flow<BigDecimal> {
        val parameters = SqlParameters()
        val sqlBody = getAccountBasicQuery(accountId, filters, parameters)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount FROM `Transaction` $sqlBody)"
        return sumTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
    }

    fun getCountForAccount(
        accountId: Uuid,
        filters: List<TransactionFilter>
    ): Flow<Int> {
        val parameters = SqlParameters()
        val sqlBody = getAccountBasicQuery(accountId, filters, parameters)
        val sqlQuery =
            "SELECT COUNT(1) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
        return countTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
    }

    private fun getAccountBasicQuery(
        accountId: Uuid,
        filters: List<TransactionFilter>,
        parameters: SqlParameters
    ): String {
        val queryBuilder = StringBuilder()
        val conditionsBuilder = StringBuilder("WHERE (`Transaction`.AccountAccountID=?)")
        parameters.add(accountId.asString())

        val filterMode = filters.find { it is TransactionFilter.TransactionTypeFilter }?.let {
            (it as TransactionFilter.TransactionTypeFilter).value
        } ?: TransactionFilterModeEnum.None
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

        if (filters.any { it !is TransactionFilter.TransactionTypeFilter }) {
            queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID")
            queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID")
            queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID")
            queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID")
            queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID")
            queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID")
            queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID")
            queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID")
            queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID")
        }

        val orConditions = ArrayList<String>()
        for (filter in filters) {
            when (filter) {
                is TransactionFilter.TextFilter -> {
                    val filterValue = filter.value.lowercase()
                    orConditions.add("(`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add(" (Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Account.Name IS NOT NULL AND (Account.Name LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(`Transaction`.Number IS NOT NULL AND (`Transaction`.Number LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(`Transaction`.Contact IS NOT NULL AND (`Transaction`.Contact LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(OtherAccount.Name IS NOT NULL AND (OtherAccount.Name LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Split.Memo IS NOT NULL AND (Split.Memo LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(SplitCategory.FullName IS NOT NULL AND (SplitCategory.FullName LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(SplitProject.FullName IS NOT NULL AND (SplitProject.FullName LIKE ?))")
                    parameters.add("%$filterValue%")

                    orConditions.add("((SELECT COUNT(1) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)")
                    parameters.add("%$filterValue%")
                }

                is TransactionFilter.DateFilter -> {
                    orConditions.add("(date(`Transaction`.Date)=date(?))")
                    parameters.add(DateTypeConverter.toString(filter.value))
                }

                is TransactionFilter.AmountFilter -> {
                    orConditions.add("((abs(`Transaction`.Amount)>=?) AND (abs(`Transaction`.Amount)<=?))")
                    parameters.add(filter.valueFrom.toDouble())
                    parameters.add(filter.valueTo.toDouble())
                }

                else -> {}
            }
        }

        if (orConditions.isNotEmpty()) {
            conditionsBuilder.append(" AND ( ")
            conditionsBuilder.append(orConditions.joinToString(" OR "))
            conditionsBuilder.append(")")
            conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID")
        }

        return "$queryBuilder $conditionsBuilder"
    }

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    abstract suspend fun get(id: Uuid): Transaction?

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    abstract fun getFlow(id: Uuid): Flow<Transaction?>

    @Query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID=:id LIMIT 1")
    abstract suspend fun getOther(id: Uuid): Transaction?

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun getLocation(transactionId: Uuid): TransactionLocation?

    @Query("SELECT EXISTS(SELECT SplitID FROM Split WHERE ParentTransactionTransactionID=:transactionId)")
    abstract suspend fun hasSplits(transactionId: Uuid): Boolean

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun getSplits(transactionId: Uuid): List<Split>

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    abstract suspend fun getSplit(splitId: Uuid): Split?

    @Query("SELECT `Transaction`.* FROM `Transaction` LEFT JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=`Transaction`.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=`Transaction`.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=`Transaction`.ProjectProjectID WHERE Date=:date AND Amount=:amount AND (:receiver IS NULL OR Receiver.Name=:receiver) AND (:category IS NULL OR Category.FullName=:category) AND (:project IS NULL OR Project.FullName=:project) AND Account.Name=:account LIMIT 1")
    abstract suspend fun find(
        date: String?,
        amount: Double,
        account: String?,
        receiver: String?,
        category: String?,
        project: String?
    ): Transaction?

    @Query("SELECT Number FROM `Transaction` WHERE (AccountAccountID=:accountId) AND CAST(CAST(Number as NUMBER) as TEXT) = Number ORDER BY Date DESC LIMIT 1")
    abstract suspend fun getLatestNumber(accountId: Uuid): String?

    @Query("SELECT * FROM `Transaction` WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    abstract suspend fun getLatestTransactionForReceiver(receiverId: Uuid): Transaction?

    @Query("SELECT count(1) > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun hasLocation(transactionId: Uuid): Boolean

    @Query("SELECT count(1) > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun hasImages(transactionId: Uuid): Boolean

    fun getReviewTransactions(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): PagingSource<Int, TransactionDetails> {
        val parameters = SqlParameters()
        val sqlBody =
            getReviewBasicQuery(reviewType, false, filter, filterMode, parameters, startMonth)
        return getTransactionsDetails(
            createTransactionsDetailsQuery(
                "SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody",
                parameters
            )
        )
    }

    fun createTransactionsDetailsQuery(
        sqlBody: String,
        parameters: SqlParameters
    ): RoomRawQuery = RoomRawQuery(
        """
    WITH
        TrdIds AS (SELECT DISTINCT TransactionID FROM ($sqlBody)),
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
            """
    ) {
        parameters.bind(it)
    }

    fun getReviewSum(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): Flow<BigDecimal> {
        val parameters = SqlParameters()
        val sqlBody =
            getReviewBasicQuery(reviewType, true, filter, filterMode, parameters, startMonth)
        val sqlQuery =
            "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount * (" + getCurrencyRateStatementForCurrency(
                "Account.CurrencyCurrencyID"
            ) + ") AS Amount FROM `Transaction` " + sqlBody + ")"
        return sumTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
    }

    fun getReviewCount(
        reviewType: ReviewType,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        startMonth: Int
    ): Flow<Int> {
        val parameters = SqlParameters()
        val sqlBody =
            getReviewBasicQuery(reviewType, false, filter, filterMode, parameters, startMonth)
        val sqlQuery =
            "SELECT COUNT(1) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
        return countTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
    }

    private fun getReviewBasicQuery(
        reviewType: ReviewType,
        needAccount: Boolean,
        filter: String,
        filterMode: TransactionFilterModeEnum,
        parameters: SqlParameters,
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
            val dateStart: LocalDateTime
            val dateEnd: LocalDateTime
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
        if (needAccount || filterValue.isNotBlank())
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
            var date: LocalDateTime? = null
            try {
                date = dateFormat.parse(filterValue)?.toLocalDateTime()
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
            conditionsBuilder.append(" OR ((SELECT COUNT(1) FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=`Transaction`.TransactionID AND Tags.Name LIKE ?) > 0)")
            parameters.add("%$filterValue%")
            conditionsBuilder.append(")")
        }
        if (conditionsBuilder.isNotEmpty()) conditionsBuilder.insert(0, " WHERE ")
        if (filterValue.isNotBlank()) conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID")
        return "$queryBuilder $conditionsBuilder"
    }

    @Query("SELECT count(1) <= 0 FROM `Transaction`")
    abstract suspend fun noTransactions(): Boolean

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT min(Date) FROM `Transaction` LIMIT 1")
    abstract suspend fun minDate(): LocalDateTime?

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT max(Date) FROM `Transaction` LIMIT 1")
    abstract suspend fun maxDate(): LocalDateTime?

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun getTransactionsFlow(query: RoomRawQuery): Flow<List<Transaction>>

    @RawQuery(observedEntities = [Transaction::class])
    abstract suspend fun getTransactions(query: RoomRawQuery): List<Transaction>

    suspend fun sumTransactions(ids: Iterable<Uuid>): BigDecimal {
        val query = String.format(
            "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE `Transaction`.TransactionID IN (%s)",
            currencyRateStatement,
            ids.joinToString(",") { "'${it.asString()}'" }
        )
        return sumTransactions(RoomRawQuery(query))
    }

    @RawQuery
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract suspend fun sumTransactions(query: RoomRawQuery): BigDecimal

    @RawQuery(observedEntities = [Transaction::class])
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun sumTransactionsLive(query: RoomRawQuery): Flow<BigDecimal>

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun countTransactionsLive(query: RoomRawQuery): Flow<Int>

    @RawQuery(observedEntities = [TransactionWithLocation::class])
    abstract fun getList(query: RoomRawQuery): Flow<List<TransactionWithLocation>>

    fun getTransactionsDetails(date: LocalDateTime): Flow<List<TransactionDetails>> {
        return getTransactionsDetailsList(
            createTransactionsDetailsQuery(
                "SELECT TransactionID FROM `Transaction` t WHERE date(t.Date)=date(?)",
                SqlParameters().apply {
                    add(DateTypeConverter.toString(date))
                }
            )
        )
    }

    @RawQuery(observedEntities = [TransactionDetails::class])
    abstract fun getTransactionsDetails(query: RoomRawQuery): PagingSource<Int, TransactionDetails>

    @RawQuery(observedEntities = [TransactionDetails::class])
    abstract fun getTransactionsDetailsList(query: RoomRawQuery): Flow<List<TransactionDetails>>

    @RawQuery(observedEntities = [ExportModel::class])
    abstract fun getExportTransactions(query: RoomRawQuery): PagingSource<Int, ExportModel>

    @Query("SELECT * FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    abstract suspend fun getImages(transactionId: Uuid): List<TransactionImage>
}
