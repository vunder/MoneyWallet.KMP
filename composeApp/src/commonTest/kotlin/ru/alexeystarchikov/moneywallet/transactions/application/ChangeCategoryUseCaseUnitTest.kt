package ru.alexeystarchikov.moneywallet.transactions.application

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ChangeCategoryUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: ChangeCategoryUseCase

    @BeforeTest
    fun setup() {
        transactionDaoMock = mock {
            everySuspend { getLocation(any()) } returns null
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { hasSplits(any()) } returns false
            everySuspend { get(any()) } returns Transaction()
            everySuspend { update(any<Transaction>()) } returns Unit
            everySuspend { update(any<Split>()) } returns Unit
        }
        accountDaoMock = mock {
            everySuspend { get(any()) } returns Account()
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
            every { tagDao } returns mock {
                everySuspend { getTags(any()) } returns emptyList()
            }
            every { categoryDao } returns mock {
                every { getFlow(any()) } returns flowOf(null)
            }
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        sut = ChangeCategoryUseCase(databaseMock)
    }

    @Test
    fun `invoke should not call DAO when list is empty`() = runTest {
        sut.invoke(Uuid.new(), emptyList())

        verifySuspend(VerifyMode.not) { transactionDaoMock.get(any()) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should update transaction category when no splits`() = runTest {
        val categoryId = Uuid.new()
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(categoryId, listOf(Uuid.new()))

        assertEquals(categoryId, transaction.categoryId)
        verifySuspend { transactionDaoMock.update(transaction) }
    }

    @Test
    fun `invoke should update each split category when transaction has splits`() = runTest {
        val categoryId = Uuid.new()
        val split = Split()
        everySuspend { transactionDaoMock.get(any()) } returns Transaction()
        everySuspend { transactionDaoMock.hasSplits(any()) } returns true
        everySuspend { transactionDaoMock.getSplits(any()) } returns listOf(split)

        sut.invoke(categoryId, listOf(Uuid.new()))

        assertEquals(categoryId, split.categoryId)
        verifySuspend { transactionDaoMock.update(split) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should skip transfer transactions`() = runTest {
        val transaction = Transaction().apply { otherTransactionId = Uuid.new() }
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(Uuid.new(), listOf(Uuid.new()))

        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Split>()) }
    }
}
