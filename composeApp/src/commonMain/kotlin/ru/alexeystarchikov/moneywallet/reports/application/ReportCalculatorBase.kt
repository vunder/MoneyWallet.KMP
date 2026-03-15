package ru.alexeystarchikov.moneywallet.reports.application

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.room.RoomRawQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.atEndOfDay
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

abstract class ReportCalculatorBase(
    protected val configuration: ReportConfiguration,
    protected val database: IMoneyWalletDatabase,
    protected val preferenceAccessor: TransactionPreferenceAccessor,
    protected val platform: Platform
) : ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Months3

    override suspend fun getChartItemTransactions(chartItem: ChartItem): Flow<PagingData<TransactionDetails>> {
        val config = PagingConfig(
            enablePlaceholders = false,
            prefetchDistance = 50,
            pageSize = 25,
            initialLoadSize = 50,
            maxSize = 200 // Must be at least pageSize + 2*prefetchDist
        )
        val query = createTransactionsQuery(chartItem)
        return Pager(
            config = config,
            pagingSourceFactory = { database.transactionDao.getTransactionsDetails(query) }
        ).flow
    }

    protected open suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        TODO("Not implemented")
    }

    fun getFrequency(): ReportFrequency =
        configuration.reportFrequency(ReportFrequency.Month)

    suspend fun getCurrency(): Currency {
        val currencyId = configuration.currencyId
        val currency =
            if (currencyId.isNotEmpty())
                database.currencyDao.get(currencyId)
            else
                database.currencyDao.main()
        currency?.setPreserveDecimals(preferenceAccessor.preserveDecimalsFlow.first())
        return currency ?: Currency.UNKNOWN
    }

    suspend fun getDateRange(): Array<LocalDateTime> {
        val dates = Array(2) { currentLocalDateTime() }
        val dateRange = configuration.getDateRange(defaultDateRange)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        return dates
    }

    private suspend fun getAllDateRange(dates: Array<LocalDateTime>) {
        dates[0] = (database.transactionDao.minDate() ?: currentLocalDateTime())
            .date
            .atTime(0, 0)
        dates[1] = (database.transactionDao.maxDate() ?: currentLocalDateTime())
            .date
            .atEndOfDay()
    }

    fun increaseDate(sourceDate: LocalDate, period: ReportFrequency): LocalDate {
        var calendar = sourceDate
        calendar = when (period) {
            ReportFrequency.Day -> calendar.plus(1, DateTimeUnit.DAY)
            ReportFrequency.Week -> {
                val fdow = platform.firstDayOfWeek
                if (calendar.dayOfWeek.isoDayNumber != fdow) {
                    val dow = calendar.dayOfWeek.isoDayNumber
                    calendar = if (fdow > dow)
                        calendar.minus(fdow - dow + 1, DateTimeUnit.DAY)
                    else
                        calendar.minus(dow - fdow, DateTimeUnit.DAY)
                }
                calendar.plus(1, DateTimeUnit.WEEK)
            }

            ReportFrequency.Month -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                calendar.plus(1, DateTimeUnit.MONTH)
            }

            ReportFrequency.Year -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                if (calendar.month != Month.JANUARY)
                    calendar = LocalDate(calendar.year, Month.JANUARY, 1)
                calendar.plus(1, DateTimeUnit.YEAR)
            }

            ReportFrequency.CustomYear -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                val month = configuration.yearStartMonth.month
                if (calendar.month != month)
                    calendar = LocalDate(calendar.year, month, 1)
                calendar.plus(1, DateTimeUnit.YEAR)
            }
        }

        return calendar
    }

    fun decreaseDate(sourceDate: LocalDate, period: ReportFrequency): LocalDate {
        var calendar = sourceDate
        calendar = when (period) {
            ReportFrequency.Day -> calendar.minus(1, DateTimeUnit.DAY)
            ReportFrequency.Week -> {
                val fdow = platform.firstDayOfWeek
                if (calendar.dayOfWeek.isoDayNumber != fdow) {
                    val dow = calendar.dayOfWeek.isoDayNumber
                    calendar = if (fdow > dow)
                        calendar.minus(fdow - dow + 1, DateTimeUnit.DAY)
                    else
                        calendar.minus(dow - fdow, DateTimeUnit.DAY)
                }
                calendar.minus(1, DateTimeUnit.WEEK)
            }

            ReportFrequency.Month -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                calendar.minus(1, DateTimeUnit.MONTH)
            }

            ReportFrequency.Year -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                if (calendar.month != Month.JANUARY)
                    calendar = LocalDate(calendar.year, Month.JANUARY, 1)
                calendar.minus(1, DateTimeUnit.YEAR)
            }

            ReportFrequency.CustomYear -> {
                if (calendar.day != 1)
                    calendar = LocalDate(calendar.year, calendar.month, 1)
                val month = configuration.yearStartMonth.month
                if (calendar.month != month)
                    calendar = LocalDate(calendar.year, month, 1)
                calendar.minus(1, DateTimeUnit.YEAR)
            }
        }

        return calendar
    }

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}
