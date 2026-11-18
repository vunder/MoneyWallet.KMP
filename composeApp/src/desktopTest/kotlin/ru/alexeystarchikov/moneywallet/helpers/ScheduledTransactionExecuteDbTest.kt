package ru.alexeystarchikov.moneywallet.helpers

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Scheduled execution against a real in-memory database: one booking per execution, all or nothing. */
class ScheduledTransactionExecuteDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val memo = object : MemoProcessor {
        override suspend fun processTemplates(input: String?, date: LocalDateTime) = input
    }
    private val due = LocalDateTime(2026, 1, 15, 0, 0)

    @AfterTest
    fun close() = database.close()

    private suspend fun accounts() = database.accountDao.all().map { it.id }

    private suspend fun monthlySchedule(
        accountId: Uuid,
        otherId: Uuid? = null,
        id: Uuid = Uuid.random()
    ) = ScheduledTransaction(
        id = id,
        accountId = accountId,
        amount = BigDecimal.fromInt(-100),
        date = due,
        otherTransactionId = otherId,
    ).apply {
        type = ScheduleType.EveryMonth
        nextPayDate = due
        isExecuteAutomatically = true
    }.also { database.scheduledTransactionDao.add(it) }

    private suspend fun transactionCount(): Long {
        var count = 0L
        database.statement("SELECT count(*) FROM `Transaction`") { step(); count = getLong(0) }
        return count
    }

    @Test
    fun executingOnceBooksOneTransactionAndAdvancesTheSchedule() = runTest {
        val schedule = monthlySchedule(accounts().first())

        val id = schedule.execute(database, memo)

        assertEquals(1, transactionCount())
        assertEquals(schedule.accountId, database.transactionDao.get(id)?.accountId)
        val next = database.scheduledTransactionDao.get(schedule.id)!!.nextPayDate
        assertTrue(next > due, "next pay date not advanced: $next")
    }

    @Test
    fun executingTwiceBooksTwoPeriodsNotTheSameOneTwice() = runTest {
        val schedule = monthlySchedule(accounts().first())

        schedule.execute(database, memo)
        val afterFirst = database.scheduledTransactionDao.get(schedule.id)!!.nextPayDate
        database.scheduledTransactionDao.get(schedule.id)!!.execute(database, memo)
        val afterSecond = database.scheduledTransactionDao.get(schedule.id)!!.nextPayDate

        assertEquals(2, transactionCount())
        assertTrue(afterSecond > afterFirst, "second run did not advance: $afterFirst -> $afterSecond")
    }

    @Test
    fun transferScheduleBooksBothSidesLinked() = runTest {
        val (from, to) = accounts().take(2)
        val fromId = Uuid.random()
        val toId = Uuid.random()
        val schedule = monthlySchedule(from, otherId = toId, id = fromId)
        monthlySchedule(to, otherId = fromId, id = toId)

        val id = schedule.execute(database, memo)

        assertEquals(2, transactionCount())
        val booked = database.transactionDao.get(id)!!
        val other = database.transactionDao.get(booked.otherTransactionId!!)!!
        assertEquals(to, other.accountId)
        assertEquals(id, other.otherTransactionId)
    }

    @Test
    fun failureAfterBookingLeavesNothingBehind() = runTest {
        val schedule = monthlySchedule(accounts().first())
        val crashing = object : IMoneyWalletDatabase by database {
            override val scheduledTransactionDao: ScheduledTransactionDao =
                object : ScheduledTransactionDao by database.scheduledTransactionDao {
                    override suspend fun updateSchedule(id: Uuid, payedCount: Int, nextPayDate: LocalDateTime) =
                        error("worker killed")
                }
        }

        assertFailsWith<IllegalStateException> { schedule.execute(crashing, memo) }

        assertEquals(0, transactionCount())
        assertEquals(due, database.scheduledTransactionDao.get(schedule.id)!!.nextPayDate)
    }
}
