package ru.alexeystarchikov.moneywallet.transactions.application

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ConfirmTransactionsUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: ConfirmTransactionsUseCase

    @BeforeTest
    fun setup() {
        transactionDaoMock = mock {
            everySuspend { getLocation(any()) } returns null
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { get(any()) } returns Transaction()
            everySuspend { update(any<Transaction>()) } returns Unit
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
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        sut = ConfirmTransactionsUseCase(databaseMock)
    }

    @Test
    fun `invoke should not update any transaction when list is empty`() = runTest {
        sut.invoke(emptyList())

        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should set isConfirmed true and update`() = runTest {
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(listOf(Uuid.new()))

        assertTrue(transaction.isConfirmed)
        verifySuspend { transactionDaoMock.update(transaction) }
    }

    @Test
    fun `invoke should process each transaction id in the list`() = runTest {
        sut.invoke((1..4).map { Uuid.new() })

        verifySuspend(VerifyMode.exactly(4)) { transactionDaoMock.get(any()) }
        verifySuspend(VerifyMode.exactly(4)) { transactionDaoMock.update(any<Transaction>()) }
    }
}
