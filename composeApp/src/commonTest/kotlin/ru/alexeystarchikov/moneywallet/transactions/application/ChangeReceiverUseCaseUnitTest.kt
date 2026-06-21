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
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ChangeReceiverUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: ChangeReceiverUseCase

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
            every { receiverDao } returns mock {
                everySuspend { get(any()) } returns null
            }
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        sut = ChangeReceiverUseCase(databaseMock)
    }

    @Test
    fun `invoke should not call DAO when list is empty`() = runTest {
        sut.invoke(Uuid.new(), emptyList())

        verifySuspend(VerifyMode.not) { transactionDaoMock.get(any()) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should update receiver and call update`() = runTest {
        val receiverId = Uuid.new()
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(receiverId, listOf(Uuid.new()))

        assertEquals(receiverId, transaction.receiverId)
        verifySuspend { transactionDaoMock.update(transaction) }
    }

    @Test
    fun `invoke should process each transaction id in the list`() = runTest {
        sut.invoke(Uuid.new(), (1..3).map { Uuid.new() })

        verifySuspend(VerifyMode.exactly(3)) { transactionDaoMock.get(any()) }
        verifySuspend(VerifyMode.exactly(3)) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should clear receiver when null is given`() = runTest {
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(null, listOf(Uuid.new()))

        assertEquals(null, transaction.receiverId)
        verifySuspend { transactionDaoMock.update(transaction) }
    }
}
