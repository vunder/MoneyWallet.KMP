package ru.alexeystarchikov.moneywallet.Reports.application

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

abstract class ReportCalculatorBase(
    protected val configuration: ReportConfiguration,
    protected val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Months3

    override fun getChartItemTransactions(chartItem: ChartItem): Flow<PagingData<TransactionDetails>> {
        val factory =
            database.transactionDao.getTransactionsDetails(createTransactionsQuery(chartItem))
                .asPagingSourceFactory()
        val config = PagingConfig(
            enablePlaceholders = false,
            prefetchDistance = 50,
            pageSize = 25,
            initialLoadSize = 50,
            maxSize = 200 // Must be at least pageSize + 2*prefetchDist
        )
        return Pager(config = config, pagingSourceFactory = factory).flow
    }

    protected open fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        TODO("Not implemented")
    }

    val frequency: ReportFrequency
        get() = configuration.reportFrequency(ReportFrequency.Month)

    fun getCurrency(): Currency {
        val currencyId = configuration.currencyId
        val currency =
            if (currencyId.isNotEmpty())
                database.currencyDao[currencyId]
            else
                database.currencyDao.main()
        currency?.setPreserveDecimals(preferenceAccessor.preserveDecimals)
        return currency ?: Currency.UNKNOWN
    }

    fun getDateRange(): Array<Date> {
        val dates = Array(2) { Date() }
        val dateRange = configuration.getDateRange(defaultDateRange)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        return dates
    }

    private fun getAllDateRange(dates: Array<Date>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = database.transactionDao.minDate() ?: Date()
        calendar.resetTime()
        dates[0] = calendar.time
        calendar.time = database.transactionDao.maxDate() ?: Date()
        calendar.resetTime()
        calendar.add(Calendar.DATE, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        dates[1] = calendar.time
    }

    fun increaseDate(calendar: Calendar, period: ReportFrequency) {
        when (period) {
            ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
            ReportFrequency.Week -> {
                val fdow = calendar.firstDayOfWeek
                if (calendar.get(Calendar.DAY_OF_WEEK) != fdow) {
                    val dow = calendar.get(Calendar.DAY_OF_WEEK)
                    if (fdow == Calendar.SUNDAY) {
                        calendar.add(Calendar.DATE, dow - 7)
                    } else {
                        calendar.add(Calendar.DATE, -dow + fdow)
                    }
                }
                calendar.add(Calendar.DATE, 7)
            }

            ReportFrequency.Month -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.add(Calendar.MONTH, 1)
            }

            ReportFrequency.Year -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                if (calendar.get(Calendar.MONTH) != Calendar.JANUARY)
                    calendar.set(Calendar.MONTH, Calendar.JANUARY)
                calendar.add(Calendar.YEAR, 1)
            }

            ReportFrequency.CustomYear -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                val month = configuration.yearStartMonth.monthValue - 1
                if (calendar.get(Calendar.MONTH) != month)
                    calendar.set(Calendar.MONTH, month)
                calendar.add(Calendar.YEAR, 1)
            }
        }
    }

    fun applyAccountsFilter(query: StringBuilder, table: String = "Transaction") {
        val accounts = configuration.accounts
        if (!accounts.isNullOrEmpty()) {
            query
                .append("AND (`$table`.AccountAccountID IN (")
                .append(accounts.joinToString(",") { "'${it.asString()}'" })
                .append("))")
                .append("\n")
        }
    }

    fun applyReceiversFilter(query: StringBuilder, table: String = "Transaction") {
        applyListCondition(
            query,
            configuration.receivers,
            configuration.considerEmptyReceiver(),
            "`$table`.ReceiverReceiverID"
        )
    }

    fun applyCategoriesFilter(query: StringBuilder, table: String): Boolean {
        return applyListCondition(
            query,
            configuration.categories,
            configuration.considerEmptyCategory(),
            "`$table`.CategoryCategoryID"
        )
    }

    fun applyProjectsFilter(query: StringBuilder, table: String): Boolean {
        return applyListCondition(
            query,
            configuration.projects,
            configuration.considerEmptyProject(),
            "`$table`.ProjectProjectID"
        )
    }

    private fun applyListCondition(
        query: StringBuilder,
        ids: List<UUID>?,
        includeEmpty: Boolean,
        field: String
    ): Boolean {
        if (includeEmpty && ids.isNullOrEmpty()) {
            return false
        }
        query.append(" AND (")
        if (!ids.isNullOrEmpty()) {
            query
                .append("(")
                .append(field)
                .append(" IN (")
                .append(ids.joinToString(",") { "'${it.asString()}'" })
                .append("))")
            if (includeEmpty) {
                query
                    .append(" OR (")
                    .append(field)
                    .append(" IS NULL)")
            }
        } else {
//            if (includeEmpty) {
//                query.append("(").append(field).append(" IS NULL)");
//            } else {
            query.append("(NOT ").append(field).append(" IS NULL)")
            //            }
        }
        query.append(")\n")
        return true
    }

    fun applyConfirmationFilter(query: StringBuilder, table: String = "Transaction") {
        val status = configuration.confirmation()
        if (status != ConfirmStatus.AnyTransaction) {
            query.append(" AND (`$table`.IsConfirmed=")
            if (status == ConfirmStatus.ConfirmedTransactions) {
                query.append("1")
            } else {
                query.append("0")
            }
            query.append(")")
        }
    }

    fun applyTagsFilter(query: StringBuilder, table: String = "Transaction") {
        val without = configuration.withoutTags()
        val ids = configuration.tags
        if (without && ids == null)
            return

        when {
            without && ids != null && ids.isEmpty() -> {
                // Transaction without any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0)")
            }

            !without && ids == null -> {
                // Transactions only with any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") > 0)")
            }

            !without && ids!!.isNotEmpty() -> {
                // Transaction with some tags only
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
            }

            without && ids!!.isNotEmpty() -> {
                // Transaction with some tags or without tags
                query
                    .append(" AND (")
                    .append("((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
                    .append(" OR (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0))")
            }
        }
    }

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}