package ru.alexeystarchikov.moneywallet.calendar.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.occurrences
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.Uuid

/**
 * Cash flow of a month (#214): completed transactions and every occurrence of the scheduled ones; only days with
 * payments are in [days]. Amounts are in the main currency and count all accounts, transfers never count.
 * Expenses are negative. Planned amounts are a part of [income] and [expenses], and include the overdue ones.
 */
class CalendarMonth private constructor(val days: Map<LocalDate, CalendarDay>) {
    val income = sum(CalendarPaymentType.Income)
    val expenses = sum(CalendarPaymentType.Expense)
    val plannedIncome = sum(CalendarPaymentType.Income, isPlanned = true)
    val plannedExpenses = sum(CalendarPaymentType.Expense, isPlanned = true)
    val net = income + expenses

    private fun sum(type: CalendarPaymentType, isPlanned: Boolean = false) = days.values
        .flatMap { it.payments }
        .filter { it.type == type && (!isPlanned || it.status != CalendarPaymentStatus.Done) }
        .sumBigDecimal { it.amount }

    /** [accounts]: both sides of a transfer; [amount]: in the main currency */
    data class Schedule(val entry: NextSevenDays.Entry, val amount: BigDecimal, val accounts: Set<Uuid>)

    /** [amount]: in the main currency */
    data class Done(val transaction: Transaction, val amount: BigDecimal)

    companion object {
        fun of(
            month: YearMonth,
            today: LocalDate,
            schedules: List<Schedule>,
            transactions: List<Done>,
            filter: CalendarFilter = CalendarFilter()
        ): CalendarMonth {
            val payments = schedules.flatMap { planned(it, month, today) } + done(transactions)
            return CalendarMonth(
                payments
                    .filter { it.date.date.yearMonth == month && filter.matches(it) }
                    .sortedBy { it.date }
                    .groupBy { it.date.date }
                    .mapValues { (_, payments) -> CalendarDay(payments) }
            )
        }

        private fun planned(item: Schedule, month: YearMonth, today: LocalDate): List<CalendarPayment> {
            val schedule = item.entry.schedule
            // The next payment may be postponed after the later ones, and out of the month
            val lastDay = maxOf(month.lastDay, schedule.nextPayDate.date)
            val dates =
                if (schedule.type == ScheduleType.Once) listOf(schedule.nextPayDate)
                else schedule.occurrences(
                    until = lastDay.plus(1, DateTimeUnit.DAY).atTime(0, 0),
                    lastScheduledDate = item.entry.lastScheduledDate,
                    now = today.atTime(0, 0)
                )
            return dates.mapIndexed { index, date ->
                CalendarPayment(
                    id = schedule.id,
                    date = date,
                    type = type(schedule.otherTransactionId, item.amount),
                    status = if (date.date < today) CalendarPaymentStatus.Overdue else CalendarPaymentStatus.Planned,
                    amount = item.amount,
                    accounts = item.accounts,
                    isNearest = index == 0
                )
            }
        }

        private fun done(transactions: List<Done>): List<CalendarPayment> {
            val accounts = transactions.associate { it.transaction.id to it.transaction.accountId }
            return transactions
                // A transfer is two transactions, the one that money leaves is shown
                .sortedBy { it.amount >= BigDecimal.ZERO }
                .distinctBy { (transaction, _) -> setOfNotNull(transaction.id, transaction.otherTransactionId) }
                .map { (transaction, amount) ->
                    CalendarPayment(
                        id = transaction.id,
                        date = transaction.date,
                        type = type(transaction.otherTransactionId, amount),
                        status = CalendarPaymentStatus.Done,
                        amount = amount,
                        accounts = setOfNotNull(transaction.accountId, accounts[transaction.otherTransactionId])
                    )
                }
        }

        private fun type(otherTransactionId: Uuid?, amount: BigDecimal) = when {
            otherTransactionId != null -> CalendarPaymentType.Transfer
            amount >= BigDecimal.ZERO -> CalendarPaymentType.Income
            else -> CalendarPaymentType.Expense
        }
    }
}

class CalendarDay(val payments: List<CalendarPayment>) {
    val net = payments.filter { it.type != CalendarPaymentType.Transfer }.sumBigDecimal { it.amount }
    val hasOnlyTransfers = payments.all { it.type == CalendarPaymentType.Transfer }
}
