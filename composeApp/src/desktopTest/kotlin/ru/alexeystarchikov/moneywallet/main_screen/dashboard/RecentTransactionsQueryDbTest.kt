package ru.alexeystarchikov.moneywallet.main_screen.dashboard

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getRecentTransactionsDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class RecentTransactionsQueryDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    @Test
    fun returnsLatestRowsNewestFirstPlusTransferPartnerOutsideWindow() = runTest {
        val from = database.accountDao.all().first()
        val to = Account(id = Uuid.random(), name = "Savings", currencyId = from.currencyId)
        database.accountDao.addAccount(to)
        val dao = database.transactionDao
        val a = Uuid.random(); val b = Uuid.random()
        // transfer: sender side is old (outside the window), receiver side is newest
        dao.add(Transaction(id = a, accountId = from.id, amount = BigDecimal.fromInt(-100), date = LocalDateTime(2026, 1, 1, 0, 0)))
        dao.add(Transaction(id = b, accountId = to.id, amount = BigDecimal.fromInt(100), otherTransactionId = a, date = LocalDateTime(2026, 3, 1, 0, 0)))
        dao.update(dao.get(a)!!.copy(otherTransactionId = b))
        repeat(3) { dao.add(Transaction(id = Uuid.random(), accountId = from.id, amount = BigDecimal.fromInt(-1), date = LocalDateTime(2026, 2, 1 + it, 0, 0))) }

        val rows = dao.getRecentTransactionsDetails(2).first()

        assertEquals(listOf(b), rows.take(1).map { it.transaction.id })
        assertEquals(3, rows.size) // newest 2 + sender side of the transfer
        assertEquals(a, rows.last().transaction.id)
        assertEquals("Savings", rows.first().accountName)
        assertEquals(from.name, rows.first().otherAccountName)
    }
}
