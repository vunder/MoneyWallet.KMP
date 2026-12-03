package ru.alexeystarchikov.moneywallet.helpers

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** CSV import "clear database": wipes everything but currencies, then restores default categories. */
class ClearAllExceptCurrenciesDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    private suspend fun count(table: String): Long {
        var count = 0L
        database.statement("SELECT count(*) FROM `$table`") { step(); count = getLong(0) }
        return count
    }

    @Test
    fun clearsEverythingButCurrenciesAndRestoresDefaultCategories() = runTest {
        val defaultCategories = count("Category")
        val currencies = count("Currency")
        val due = LocalDateTime(2026, 1, 15, 0, 0)
        ScheduledTransaction(
            id = Uuid.random(),
            accountId = database.accountDao.all().first().id,
            amount = BigDecimal.fromInt(-100),
            date = due,
        ).apply {
            type = ScheduleType.EveryMonth
            nextPayDate = due
            isExecuteAutomatically = true
        }.also { database.scheduledTransactionDao.add(it) }
            .execute(database, object : MemoProcessor {
                override suspend fun processTemplates(input: String?, date: LocalDateTime) = input
            })
        database.statement("INSERT INTO Category (CategoryID, Name, FullName, IsIncome) VALUES (randomblob(16),'x','x',0)") { step() }
        assertTrue(count("Transaction") > 0)

        database.runInTransaction { database.clearAllExceptCurrencies() }

        listOf("Account", "Transaction", "Split", "ScheduledTransaction", "Tags", "Project", "Receiver", "Budget")
            .forEach { assertEquals(0, count(it), it) }
        assertEquals(defaultCategories, count("Category"))
        assertEquals(currencies, count("Currency"))
    }
}
