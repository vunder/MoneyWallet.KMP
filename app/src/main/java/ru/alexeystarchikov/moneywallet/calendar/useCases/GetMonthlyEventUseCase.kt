package ru.alexeystarchikov.moneywallet.calendar.useCases

import android.util.Log
import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date

class GetMonthlyEventUseCase(private val database: MoneyWalletDatabase) {
    operator fun invoke(month: YearMonth): Flow<Map<LocalDate, PersistentList<Int>>> {
        val startDate = Date.from(
            month.atDay(1).minusDays(6).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
        )
        val endDate = Date.from(
            month.atDay(month.lengthOfMonth()).plusDays(6).atStartOfDay()
                .atZone(ZoneId.systemDefault()).toInstant()
        )
        Log.d("Calendar", "startDate=$startDate")
        Log.d("Calendar", "endDate=$endDate")

        val transactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)>=date(?) AND date(Date)<=date(?) ORDER BY Date",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )
        val scheduledTransactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `ScheduledTransaction` WHERE date(NextPayDate)>=date(?) AND date(NextPayDate)<=date(?) AND Type<>0 ORDER BY NextPayDate",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )

        return combine(
            database.transactionDao.getTransactionsFlow(transactionQuery),
            database.scheduledTransactionDao.getScheduleFlow(scheduledTransactionQuery)
        ) { transactions, schedules ->
            val info = mutableMapOf<LocalDate, PersistentList<Int>>()
            val sg = schedules.groupBy {
                it.nextPayDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                    .atStartOfDay()
                    .toLocalDate()
            }
            val tg = transactions.groupBy {
                it.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay()
                    .toLocalDate()
            }
            (sg.keys + tg.keys).forEach {
                val sl = sg[it]?.map { x -> x.date to 0 } ?: emptyList()
                val tl = tg[it]?.map { x ->
                    val key = when {
                        x.otherTransactionId != null -> 1
                        x.otherTransactionId == null && x.amount > BigDecimal.ZERO -> 2
                        x.otherTransactionId == null && x.amount <= BigDecimal.ZERO -> 3
                        else -> 4
                    }
                    x.date to key
                } ?: emptyList()
                info[it] = (sl + tl)
                    .sortedBy { x -> x.first }
                    .map { it.second }
                    .toPersistentList()
            }

            return@combine info
        }
    }
}
