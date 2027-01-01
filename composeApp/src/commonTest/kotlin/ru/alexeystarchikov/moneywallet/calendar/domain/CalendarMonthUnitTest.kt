package ru.alexeystarchikov.moneywallet.calendar.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class CalendarMonthUnitTest {
    // Tuesday, as in the mockups of #214
    private val today = LocalDate(2026, 12, 15)
    private val december = YearMonth(2026, 12)
    private val checking = Uuid.random()
    private val savings = Uuid.random()

    private fun d(day: Int, month: Int = 12, year: Int = 2026) = LocalDateTime(year, month, day, 0, 0)
    private fun n(value: Int) = BigDecimal.fromInt(value)

    private fun schedule(
        type: ScheduleType,
        next: LocalDateTime,
        amount: Int = -100,
        repeatCount: Int? = null,
        businessDays: Boolean = false,
        lastScheduled: LocalDateTime? = null,
        other: Uuid? = null
    ) = CalendarMonth.Schedule(
        NextSevenDays.Entry(
            ScheduledTransaction(
                id = Uuid.random(),
                type = type,
                date = lastScheduled ?: next,
                nextPayDate = next,
                amount = n(amount),
                repeatCount = repeatCount,
                isBusinessDaysOnly = businessDays,
                otherTransactionId = other
            ),
            lastScheduled
        ),
        amount = n(amount),
        accounts = if (other == null) setOf(checking) else setOf(checking, savings)
    )

    private fun done(day: Int, amount: Int, account: Uuid = checking, month: Int = 12) = CalendarMonth.Done(
        Transaction(id = Uuid.random(), date = d(day, month), amount = n(amount), accountId = account),
        n(amount)
    )

    private fun doneTransfer(day: Int, amount: Int): List<CalendarMonth.Done> {
        val from = Uuid.random()
        val to = Uuid.random()
        return listOf(
            CalendarMonth.Done(Transaction(to, null, d(day), savings, n(amount), otherTransactionId = from), n(amount)),
            CalendarMonth.Done(Transaction(from, null, d(day), checking, n(-amount), otherTransactionId = to), n(-amount))
        )
    }

    private fun month(
        schedules: List<CalendarMonth.Schedule> = emptyList(),
        done: List<CalendarMonth.Done> = emptyList(),
        month: YearMonth = december,
        filter: CalendarFilter = CalendarFilter()
    ) = CalendarMonth.of(month, today, schedules, done, filter)

    private fun CalendarMonth.datesOf(status: CalendarPaymentStatus) =
        days.filterValues { day -> day.payments.any { it.status == status } }.keys.map { it.day }.sorted()

    @Test
    fun everyOccurrenceOfTheMonthIsPlanned() {
        val result = month(listOf(schedule(ScheduleType.EveryWeek, d(17))))

        assertEquals(listOf(17, 24, 31), result.datesOf(CalendarPaymentStatus.Planned))
        assertEquals(
            listOf(true, false, false),
            result.days.entries.sortedBy { it.key }.map { it.value.payments.single().isNearest }
        )
    }

    @Test
    fun aLaterMonthHasOnlyItsOwnOccurrences() {
        val result = month(listOf(schedule(ScheduleType.EveryWeek, d(17))), month = YearMonth(2027, 1))

        assertEquals(listOf(7, 14, 21, 28), result.datesOf(CalendarPaymentStatus.Planned))
        assertTrue(result.days.values.none { it.payments.single().isNearest })
    }

    @Test
    fun occurrencesStopAtTheRepeatCount() {
        val result = month(listOf(schedule(ScheduleType.EveryWeek, d(17), repeatCount = 2)))

        assertEquals(listOf(17, 24), result.datesOf(CalendarPaymentStatus.Planned))
    }

    @Test
    fun occurrencesMoveToWorkingDays() {
        // 19 December is Saturday
        val result = month(listOf(schedule(ScheduleType.Once, d(19)), schedule(ScheduleType.EveryNDays, d(18), businessDays = true, repeatCount = 2)))

        assertEquals(listOf(18, 19, 21), result.datesOf(CalendarPaymentStatus.Planned))
    }

    @Test
    fun missedOccurrencesAreOverdueOnTheirPlannedDates() {
        val result = month(listOf(schedule(ScheduleType.EveryWeek, d(3))))

        assertEquals(listOf(3, 10), result.datesOf(CalendarPaymentStatus.Overdue))
        assertEquals(listOf(17, 24, 31), result.datesOf(CalendarPaymentStatus.Planned))
        assertTrue(result.days.getValue(LocalDate(2026, 12, 3)).payments.single().isNearest)
        assertFalse(result.days.getValue(LocalDate(2026, 12, 10)).payments.single().isNearest)
    }

    @Test
    fun aPaymentPostponedToTheNextMonthKeepsItsLaterOccurrences() {
        // The one of 17 December was postponed to 5 January
        val postponed = schedule(ScheduleType.EveryWeek, d(5, 1, 2027), lastScheduled = d(17))

        val result = month(listOf(postponed))

        assertEquals(listOf(24, 31), result.datesOf(CalendarPaymentStatus.Planned))
        assertTrue(result.days.values.none { it.payments.single().isNearest })
    }

    @Test
    fun totalsHaveDoneAndPlannedPayments() {
        val result = month(
            schedules = listOf(schedule(ScheduleType.Once, d(25), amount = 800), schedule(ScheduleType.Once, d(13), amount = -112)),
            done = listOf(done(11, 3200), done(12, -211), done(30, -999, month = 11))
        )

        assertEquals(n(4000), result.income)
        assertEquals(n(800), result.plannedIncome)
        assertEquals(n(-323), result.expenses)
        assertEquals(n(-112), result.plannedExpenses)
        assertEquals(n(3677), result.net)
    }

    @Test
    fun aDayHasItsNetAmount() {
        val result = month(listOf(schedule(ScheduleType.Once, d(15), amount = -11)), listOf(done(15, -42), done(15, 100)))

        val day = result.days.getValue(today)
        assertEquals(n(47), day.net)
        assertEquals(3, day.payments.size)
        assertFalse(day.hasOnlyTransfers)
    }

    @Test
    fun aTransferIsOnePaymentOutsideOfTheTotals() {
        val result = month(
            schedules = listOf(schedule(ScheduleType.Once, d(21), amount = -600, other = Uuid.random())),
            done = doneTransfer(6, 250)
        )

        assertEquals(setOf(6, 21), result.days.keys.map { it.day }.toSet())
        assertTrue(result.days.values.all { it.hasOnlyTransfers })
        // The side that money leaves, as in the schedule list
        val done = result.days.getValue(LocalDate(2026, 12, 6)).payments.single()
        assertEquals(n(-250), done.amount)
        assertEquals(setOf(checking, savings), done.accounts)
        assertEquals(n(0), result.net)
        assertEquals(n(0), result.income)
        assertEquals(n(0), result.expenses)
    }

    private fun filtered(filter: CalendarFilter) = month(
        schedules = listOf(schedule(ScheduleType.EveryWeek, d(10))),
        done = listOf(done(1, -64), done(2, 500, account = savings)) + doneTransfer(6, 250),
        filter = filter
    )

    @Test
    fun theFilterHidesDoneOrPlannedPayments() {
        val planned = filtered(CalendarFilter(isDoneShown = false))
        assertEquals(setOf(10, 17, 24, 31), planned.days.keys.map { it.day }.toSet())
        assertEquals(n(-400), planned.net)

        val done = filtered(CalendarFilter(isPlannedShown = false))
        assertEquals(setOf(1, 2, 6), done.days.keys.map { it.day }.toSet())
        assertEquals(n(436), done.net)
    }

    @Test
    fun theFilterShowsPaymentsOfATypeOnly() {
        val result = filtered(CalendarFilter(types = setOf(CalendarPaymentType.Income, CalendarPaymentType.Transfer)))

        assertEquals(setOf(2, 6), result.days.keys.map { it.day }.toSet())
        assertEquals(n(500), result.income)
        assertEquals(n(0), result.expenses)
    }

    @Test
    fun theFilterByAccountHasItsTransfersButDoesNotCountThem() {
        val result = filtered(CalendarFilter(accounts = setOf(savings)))

        assertEquals(setOf(2, 6), result.days.keys.map { it.day }.toSet())
        assertTrue(result.days.getValue(LocalDate(2026, 12, 6)).hasOnlyTransfers)
        assertEquals(n(500), result.net)
    }

    @Test
    fun theFilterIsActiveWhenItHidesSomething() {
        assertFalse(CalendarFilter().isActive)
        assertTrue(CalendarFilter(isDoneShown = false).isActive)
        assertTrue(CalendarFilter(types = setOf(CalendarPaymentType.Income)).isActive)
        assertTrue(CalendarFilter(accounts = setOf(savings)).isActive)
    }
}
