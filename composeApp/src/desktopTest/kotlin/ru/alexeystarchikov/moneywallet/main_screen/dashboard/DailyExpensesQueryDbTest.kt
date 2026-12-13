package ru.alexeystarchikov.moneywallet.main_screen.dashboard

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getDailyExpenses
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DailyExpensesQueryDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    @Test
    fun sumsExpensesPerDayWithoutIncomeOrTransfers() = runTest {
        val account = database.accountDao.all().first()
        val other = Account(id = Uuid.random(), name = "Other", currencyId = account.currencyId)
        database.accountDao.addAccount(other)
        val dao = database.transactionDao
        fun tx(amount: Int, date: LocalDateTime, acc: Uuid = account.id) =
            Transaction(id = Uuid.random(), accountId = acc, amount = BigDecimal.fromInt(amount), date = date)

        dao.add(tx(-10, LocalDateTime(2026, 12, 1, 9, 0)))
        dao.add(tx(-5, LocalDateTime(2026, 12, 1, 23, 59)))
        dao.add(tx(-3, LocalDateTime(2026, 12, 2, 0, 0)))
        dao.add(tx(100, LocalDateTime(2026, 12, 2, 10, 0)))   // income
        dao.add(tx(-50, LocalDateTime(2026, 11, 30, 10, 0)))  // before range
        val a = tx(-7, LocalDateTime(2026, 12, 2, 10, 0)); val b = tx(7, LocalDateTime(2026, 12, 2, 10, 0), other.id).copy(otherTransactionId = a.id)
        dao.add(a); dao.add(b); dao.update(a.copy(otherTransactionId = b.id)) // transfer

        val rows = dao.getDailyExpenses(LocalDateTime(2026, 12, 1, 0, 0), LocalDateTime(2027, 1, 1, 0, 0)).first()
            .associate { it.day to it.amount.intValue(false) }

        assertEquals(mapOf("2026-12-01" to -15, "2026-12-02" to -3), rows)
    }
}
