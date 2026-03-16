package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import kotlin.uuid.Uuid

fun createTransactionsDetailsSqlQuery(
    sqlBody: String
) =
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

fun TransactionDao.createTransactionsDetailsQuery(
    sqlBody: String,
    parameters: SqlParameters
): RoomRawQuery = RoomRawQuery(createTransactionsDetailsSqlQuery(sqlBody)) {
    parameters.bind(it)
}

fun TransactionDao.getReviewTransactions(filters: List<TransactionFilter>): PagingSource<Int, TransactionDetails> {
    val parameters = SqlParameters()
    val sqlBody = getReviewBasicQuery(false, filters, parameters)
    return getTransactionsDetails(
        createTransactionsDetailsQuery(
            "SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody",
            parameters
        )
    )
}

fun TransactionDao.getReviewSum(
    filters: List<TransactionFilter>
): Flow<BigDecimal> {
    val parameters = SqlParameters()
    val sqlBody = getReviewBasicQuery(true, filters, parameters)
    val sqlQuery =
        "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount * (" + getCurrencyRateStatementForCurrency(
            "Account.CurrencyCurrencyID"
        ) + ") AS Amount FROM `Transaction` " + sqlBody + ")"
    return sumTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
}

fun TransactionDao.getReviewCount(
    filters: List<TransactionFilter>
): Flow<Int> {
    val parameters = SqlParameters()
    val sqlBody = getReviewBasicQuery(false, filters, parameters)
    val sqlQuery =
        "SELECT COUNT(1) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
    return countTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
}

private fun TransactionDao.getReviewBasicQuery(
    needAccount: Boolean,
    filters: List<TransactionFilter>,
    parameters: SqlParameters
): String {
    val queryBuilder = StringBuilder()
    val conditionsBuilder = StringBuilder()
    val andConditions = ArrayList<String>()

    val filterMode = filters.find { it is TransactionFilter.TransactionTypeFilter }?.let {
        (it as TransactionFilter.TransactionTypeFilter).value
    } ?: TransactionFilterModeEnum.None
    when (filterMode) {
        TransactionFilterModeEnum.ConfirmedOnly, TransactionFilterModeEnum.NotConfirmedOnly -> {
            andConditions.add("(`Transaction`.IsConfirmed=?)")
            parameters.add(filterMode == TransactionFilterModeEnum.ConfirmedOnly)
        }

        TransactionFilterModeEnum.ExcludeTransfers -> {
            andConditions.add("(`Transaction`.OtherTransactionTransactionID IS NULL)")
        }

        TransactionFilterModeEnum.TransfersOnly -> {
            andConditions.add("(`Transaction`.OtherTransactionTransactionID IS NOT NULL)")
        }

        TransactionFilterModeEnum.Incomes -> {
            andConditions.add("(`Transaction`.Amount>0)")
        }

        TransactionFilterModeEnum.Expenses -> {
            andConditions.add("(`Transaction`.Amount<=0)")
        }

        else -> {}
    }

    val dateRangeFilter = filters.find { it is TransactionFilter.DateRangeFilter }?.let {
        it as TransactionFilter.DateRangeFilter
    }
    if (dateRangeFilter !== null) {
        andConditions.add("((date(`Transaction`.Date)>=date(?)) AND (date(`Transaction`.Date)<date(?)))")
        parameters.add(DateTypeConverter.toString(dateRangeFilter.start))
        parameters.add(DateTypeConverter.toString(dateRangeFilter.end))

        if (filters.any { it is TransactionFilter.ExpensesFilter })
            andConditions.add("(`Transaction`.Amount<=0)")
        else if (filters.any { it is TransactionFilter.IncomesFilter })
            andConditions.add("(`Transaction`.Amount>0)")
    }

    val hasFilter = filters.any {
        it is TransactionFilter.TextFilter
                || it is TransactionFilter.DateFilter
                || it is TransactionFilter.AmountFilter
    }
    if (needAccount || hasFilter)
        queryBuilder.append(" LEFT JOIN Account ON `Transaction`.AccountAccountID=Account.AccountID")
    if (hasFilter) {
        queryBuilder.append(" LEFT JOIN Split ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID")
        queryBuilder.append(" LEFT JOIN Category ON `Transaction`.CategoryCategoryID=Category.CategoryID")
        queryBuilder.append(" LEFT JOIN Project ON `Transaction`.ProjectProjectID=Project.ProjectID")
        queryBuilder.append(" LEFT JOIN Receiver ON `Transaction`.ReceiverReceiverID=Receiver.ReceiverID")
        queryBuilder.append(" LEFT JOIN `Transaction` as OtherTransaction ON `Transaction`.OtherTransactionTransactionID=OtherTransaction.TransactionID")
        queryBuilder.append(" LEFT JOIN Account as OtherAccount ON OtherTransaction.AccountAccountID=OtherAccount.AccountID")
        queryBuilder.append(" LEFT JOIN Category AS SplitCategory ON Split.CategoryCategoryID=SplitCategory.CategoryID")
        queryBuilder.append(" LEFT JOIN Project AS SplitProject ON Split.ProjectProjectID=SplitProject.ProjectID")

        val orConditions = ArrayList<String>()
        for (filter in filters) {
            when (filter) {
                is TransactionFilter.TextFilter -> {
                    val filterValue = filter.value
                    orConditions.add("(`Transaction`.Memo IS NOT NULL AND (`Transaction`.Memo LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Receiver.Name IS NOT NULL AND (Receiver.Name LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Category.FullName IS NOT NULL AND (Category.FullName LIKE ?))")
                    parameters.add("%$filterValue%")
                    orConditions.add("(Project.FullName IS NOT NULL AND (Project.FullName LIKE ?))")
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
            andConditions.add("( " + orConditions.joinToString(" OR ") + " )")
        }
    }
    if (andConditions.isNotEmpty()) {
        conditionsBuilder
            .insert(0, " WHERE ")
            .append(andConditions.joinToString(" AND "))
    }
    if (hasFilter)
        conditionsBuilder.append(" GROUP BY `Transaction`.TransactionID")
    return "$queryBuilder $conditionsBuilder"
}

suspend fun TransactionDao.sumTransactions(ids: Iterable<Uuid>): BigDecimal {
    val idString = ids.joinToString(",") { "'${it.asString()}'" }
    val query = """
        SELECT
            total(`Transaction`.Amount * ($currencyRateStatement))
        FROM `Transaction`
        JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID
        WHERE `Transaction`.TransactionID IN (${idString})
    """
    return sumTransactions(RoomRawQuery(query))
}

fun TransactionDao.getTransactionsDetails(date: LocalDateTime): Flow<List<TransactionDetails>> {
    return getTransactionsDetailsList(
        createTransactionsDetailsQuery(
            "SELECT TransactionID FROM `Transaction` t WHERE date(t.Date)=date(?)",
            SqlParameters().apply {
                add(DateTypeConverter.toString(date))
            }
        )
    )
}

fun TransactionDao.getForAccount(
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

fun TransactionDao.getSumForAccount(
    accountId: Uuid,
    filters: List<TransactionFilter>
): Flow<BigDecimal> {
    val parameters = SqlParameters()
    val sqlBody = getAccountBasicQuery(accountId, filters, parameters)
    val sqlQuery =
        "SELECT TOTAL(Amount) FROM (SELECT `Transaction`.Amount FROM `Transaction` $sqlBody)"
    return sumTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
}

suspend fun TransactionDao.sumAccountTransactions(ids: Iterable<Uuid>): BigDecimal {
    val idString = ids.joinToString(",") { "'${it.asString()}'" }
    val query = """
        SELECT
            TOTAL(`Transaction`.Amount)
        FROM `Transaction`
        WHERE `Transaction`.TransactionID IN (${idString})
    """
    return sumTransactions(RoomRawQuery(query))
}

fun TransactionDao.getCountForAccount(
    accountId: Uuid,
    filters: List<TransactionFilter>
): Flow<Int> {
    val parameters = SqlParameters()
    val sqlBody = getAccountBasicQuery(accountId, filters, parameters)
    val sqlQuery =
        "SELECT COUNT(1) FROM (SELECT `Transaction`.TransactionID FROM `Transaction` $sqlBody)"
    return countTransactionsLive(RoomRawQuery(sqlQuery) { parameters.bind(it) })
}

private fun TransactionDao.getAccountBasicQuery(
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
