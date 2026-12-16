package ru.alexeystarchikov.moneywallet.main_screen.dashboard

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getExpensesByCategory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ExpensesByCategoryQueryDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    private val day = LocalDateTime(2026, 12, 10, 12, 0)

    @Test
    fun splitsOrTransactionExpensesOnlyNoTransfers() = runTest {
        val account = database.accountDao.all().first()
        val other = Account(id = Uuid.random(), name = "Other", currencyId = account.currencyId)
        database.accountDao.addAccount(other)
        val food = Category(id = Uuid.random(), name = "TestFood")
        val fun_ = Category(id = Uuid.random(), name = "TestFun")
        database.categoryDao.add(food); database.categoryDao.add(fun_)
        val dao = database.transactionDao
        fun tx(amount: Int, category: Uuid? = null, date: LocalDateTime = day, acc: Uuid = account.id) =
            Transaction(id = Uuid.random(), accountId = acc, amount = BigDecimal.fromInt(amount), categoryId = category, date = date)

        dao.add(tx(-10, food.id))                                  // plain
        val split = tx(-30, food.id); dao.add(split)               // split: header category ignored
        dao.add(Split(id = Uuid.random(), transactionId = split.id, amount = BigDecimal.fromInt(-20), categoryId = fun_.id))
        dao.add(Split(id = Uuid.random(), transactionId = split.id, amount = BigDecimal.fromInt(-10), categoryId = food.id))
        dao.add(tx(-4))                                            // uncategorised
        dao.add(tx(100, food.id))                                  // income: excluded
        dao.add(tx(-50, food.id, LocalDateTime(2026, 11, 1, 0, 0))) // outside range
        val a = tx(-7); val b = tx(7, acc = other.id).copy(otherTransactionId = a.id)
        dao.add(a); dao.add(b); dao.update(a.copy(otherTransactionId = b.id)) // transfer: excluded

        val rows = dao.getExpensesByCategory(LocalDateTime(2026, 12, 1, 0, 0), LocalDateTime(2027, 1, 1, 0, 0)).first()
            .associate { it.categoryId to it.amount.intValue(false) }

        assertEquals(mapOf(food.id to -20, fun_.id to -20, null to -4), rows)
    }
}
