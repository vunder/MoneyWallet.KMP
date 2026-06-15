package ru.alexeystarchikov.moneywallet.calendar.useCases

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.toImmutableList

interface GetMonthlyEventUseCase {
    operator fun invoke(month: LocalDate): Flow<Map<LocalDate, ImmutableList<Int>>>
}

class GetMonthlyEventUseCaseImpl(private val database: IMoneyWalletDatabase) :
    GetMonthlyEventUseCase {
    override operator fun invoke(month: LocalDate): Flow<Map<LocalDate, ImmutableList<Int>>> {
        val startDate = LocalDate(month.year, month.month, 1)
            .minus(6, DateTimeUnit.DAY)
            .atTime(0, 0)
        val endDate = LocalDate(month.year, month.month, month.daysInMonth())
            .plus(6, DateTimeUnit.DAY)
            .atTime(0, 0)
        Log.d("Calendar", "startDate=$startDate")
        Log.d("Calendar", "endDate=$endDate")

        val transactionQuery = RoomRawQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)>=date(?) AND date(Date)<=date(?) ORDER BY Date"
        ) {
            it.bindText(1, DateTypeConverter.toString(startDate))
            it.bindText(2, DateTypeConverter.toString(endDate))
        }
        val scheduledTransactionQuery = RoomRawQuery(
            "SELECT * FROM `ScheduledTransaction` WHERE date(NextPayDate)>=date(?) AND date(NextPayDate)<=date(?) AND Type>0 ORDER BY NextPayDate"
        ) {
            it.bindText(1, DateTypeConverter.toString(startDate))
            it.bindText(2, DateTypeConverter.toString(endDate))
        }

        return combine(
            database.transactionDao.getTransactionsFlow(transactionQuery),
            database.scheduledTransactionDao.getScheduleFlow(scheduledTransactionQuery)
        ) { transactions, schedules ->
            val info = mutableMapOf<LocalDate, ImmutableList<Int>>()
            val sg = schedules.groupBy { it.nextPayDate.date }
            val tg = transactions.groupBy { it.date.date }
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
                    .map { x -> x.second }
                    .toImmutableList()
            }

            return@combine info
        }
    }
}
