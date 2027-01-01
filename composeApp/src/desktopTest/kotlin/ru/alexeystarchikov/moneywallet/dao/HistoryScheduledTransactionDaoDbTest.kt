package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** Planned dates and accounts of a monthly schedule's history against a real in-memory database. */
class HistoryScheduledTransactionDaoDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val dao = database.historyScheduledTransactionDao
    private val scheduleId = Uuid.random()

    @AfterTest
    fun close() = database.close()

    private val sep7 = LocalDate(2026, 9, 7)
    private val oct5 = LocalDate(2026, 10, 5)
    private val oct7 = LocalDate(2026, 10, 7)
    private val oct9 = LocalDate(2026, 10, 9)
    private val nov5 = LocalDate(2026, 11, 5)
    private val dec5 = LocalDate(2026, 12, 5)

    private suspend fun add(
        mode: ScheduleEditHistory,
        processed: LocalDateTime,
        next: LocalDate,
        payedCount: Int = 0,
        start: LocalDate = sep7,
        accountId: Uuid? = null,
        executedId: Uuid? = null
    ): Uuid {
        val entry = HistoryScheduledTransaction(
            id = Uuid.random(),
            editMode = mode,
            executedTransactionId = executedId,
            processingDate = processed,
            parentId = scheduleId,
            accountId = accountId ?: database.accountDao.all().first().id,
            type = ScheduleType.EveryMonth,
            date = start.atTime(0, 0),
            nextPayDate = next.atTime(0, 0),
            payedCount = payedCount
        )
        dao.add(entry)
        return entry.id
    }

    private suspend fun addAccount(name: String): Uuid {
        val currencyId = database.accountDao.all().first().currencyId
        val account = Account(id = Uuid.random(), name = name, currencyId = currencyId)
        database.accountDao.addAccount(account)
        return account.id
    }

    /** Both sides link to each other, as the app records them: only the schedule's own side has a type. */
    private suspend fun addTransfer(from: Uuid, to: Uuid): Uuid {
        val id = add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7, accountId = from)
        val otherSide = HistoryScheduledTransaction(
            id = Uuid.random(),
            processingDate = sep7.atTime(8, 0),
            parentId = Uuid.random(),
            accountId = to,
            otherId = id,
            type = ScheduleType.None,
            nextPayDate = sep7.atTime(0, 0)
        )
        dao.add(otherSide)
        dao.update(assertNotNull(dao.getHistoryItem(id)).schedule.copy(otherId = otherSide.id))
        return id
    }

    /** Oldest entry first. */
    private suspend fun history(): List<ScheduleHistoryDetails> {
        val page = dao.getHistory(scheduleId)
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 50, placeholdersEnabled = false))
        return assertIs<PagingSource.LoadResult.Page<Int, ScheduleHistoryDetails>>(page).data.reversed()
    }

    private suspend fun plannedDates() = history().map { it.plannedDate?.date }

    private suspend fun lastScheduledDate() = dao.getLastHistory(scheduleId).first()?.nextPayDate?.date

    @Test
    fun onlyAnExecutionWithAnExistingTransactionHasOne() = runTest {
        val transaction = Transaction(id = Uuid.random(), accountId = database.accountDao.all().first().id)
        database.transactionDao.add(transaction)
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7)
        add(ScheduleEditHistory.Execute, sep7.atTime(9, 0), oct5, payedCount = 1, executedId = transaction.id)
        add(ScheduleEditHistory.Execute, oct5.atTime(9, 0), nov5, payedCount = 2, executedId = Uuid.random())

        assertEquals(listOf(false, true, false), history().map { it.hasTransaction })
    }

    @Test
    fun scheduleDetailsAreEmptyAfterTheScheduleIsDeleted() = runTest {
        val accounts = listOf(addAccount("Checking"), addAccount("Savings"))
        val (own, other) = accounts.map {
            ScheduledTransaction(id = Uuid.random(), accountId = it, type = ScheduleType.EveryMonth)
        }
        own.otherTransactionId = other.id
        listOf(own, other).forEach { database.scheduledTransactionDao.add(it) }

        val details = database.scheduledTransactionDao.getScheduleDetails(own.id)
        assertEquals("Checking" to "Savings", details.first()?.let { it.accountName to it.otherAccountName })

        database.scheduledTransactionDao.remove(own)
        assertNull(details.first())
    }

    @Test
    fun executionsWithoutEditsShowTheirOwnDueDates() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7)
        add(ScheduleEditHistory.Execute, sep7.atTime(9, 0), oct5, payedCount = 1)
        add(ScheduleEditHistory.ExecuteAutomatically, oct5.atTime(9, 0), nov5, payedCount = 2)
        add(ScheduleEditHistory.EditAndExecute, nov5.atTime(9, 0), dec5, payedCount = 3)

        assertEquals(listOf(null, sep7, oct5, nov5), plannedDates())
    }

    @Test
    fun executionAfterAPostponeKeepsTheOriginalDueDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.Execute, oct7.atTime(9, 0), nov5, payedCount = 1)

        assertEquals(oct5, plannedDates().last())
    }

    @Test
    fun dueDateIncludesPostpones() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.EditAndExecute, oct7.atTime(9, 0), nov5, payedCount = 1)

        assertEquals(listOf(null, oct5, oct7), history().map { it.dueDate?.date })
    }

    @Test
    fun executionAfterTwoPostponesKeepsTheOriginalDueDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7)
        add(ScheduleEditHistory.Execute, sep7.atTime(9, 0), oct5, payedCount = 1)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7, payedCount = 1)
        add(ScheduleEditHistory.Postpone, oct7.atTime(9, 0), oct9, payedCount = 1)
        add(ScheduleEditHistory.Execute, oct9.atTime(9, 0), nov5, payedCount = 2)

        assertEquals(oct5, plannedDates().last())
    }

    @Test
    fun editAfterAnExecutionComparesFieldsWithTheCreateEntryButDatesWithTheExecution() = runTest {
        val created = add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7)
        add(ScheduleEditHistory.Execute, sep7.atTime(9, 0), oct5, payedCount = 1)
        add(ScheduleEditHistory.Edit, sep7.atTime(10, 0), oct5, payedCount = 1)

        val edit = history().last()
        assertEquals(oct5, edit.plannedDate?.date)
        assertEquals(created, edit.previousHistoryId)
    }

    @Test
    fun editAfterAPostponeStartsFromThePostponedDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.Edit, oct5.atTime(10, 0), oct7)

        assertEquals(oct7, plannedDates().last())
    }

    @Test
    fun editsKeepingThePostponedDateDoNotReplaceTheOriginalDueDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.Edit, oct5.atTime(10, 0), oct7)
        add(ScheduleEditHistory.Edit, oct5.atTime(11, 0), oct7)
        assertEquals(oct5, lastScheduledDate())

        add(ScheduleEditHistory.Execute, oct7.atTime(9, 0), nov5, payedCount = 1)
        assertEquals(oct5, plannedDates().last())
        assertEquals(nov5, lastScheduledDate())
    }

    @Test
    fun editMovingTheScheduleReplacesTheOriginalDueDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.Edit, oct5.atTime(10, 0), oct9, start = oct9)
        assertEquals(oct9, lastScheduledDate())

        add(ScheduleEditHistory.Execute, oct9.atTime(9, 0), nov5, payedCount = 1, start = oct9)
        assertEquals(oct9, plannedDates().last())
    }

    @Test
    fun editSettingTheStartToThePostponedDateReplacesTheOriginalDueDate() = runTest {
        add(ScheduleEditHistory.Create, sep7.atTime(8, 0), oct5)
        add(ScheduleEditHistory.Postpone, oct5.atTime(9, 0), oct7)
        add(ScheduleEditHistory.Edit, oct5.atTime(10, 0), oct7, start = oct7)

        assertEquals(oct7, lastScheduledDate())
    }

    @Test
    fun firstEntryHasNoPlannedDate() = runTest {
        add(ScheduleEditHistory.Execute, sep7.atTime(9, 0), oct5, payedCount = 1)

        assertEquals(listOf<LocalDate?>(null), plannedDates())
    }

    @Test
    fun transferShowsTheAccountOnItsOtherSide() = runTest {
        val transferId = addTransfer(from = addAccount("Wallet"), to = addAccount("Savings"))

        val entry = history().single()
        assertEquals("Wallet", entry.account.name)
        assertEquals("Savings", entry.otherAccount?.name)
        assertEquals("Savings", dao.getHistoryItem(transferId)?.otherAccount?.name)
    }

    @Test
    fun regularScheduleHasNoOtherAccount() = runTest {
        val id = add(ScheduleEditHistory.Create, sep7.atTime(8, 0), sep7)

        assertNull(history().single().otherAccount)
        assertNull(assertNotNull(dao.getHistoryItem(id)).otherAccount)
    }
}
