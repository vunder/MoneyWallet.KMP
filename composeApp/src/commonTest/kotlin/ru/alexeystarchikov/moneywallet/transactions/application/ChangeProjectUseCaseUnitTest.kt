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
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ChangeProjectUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: ChangeProjectUseCase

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
            every { projectDao } returns mock {
                everySuspend { get(any()) } returns null
            }
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        sut = ChangeProjectUseCase(databaseMock)
    }

    @Test
    fun `invoke should not call DAO when list is empty`() = runTest {
        sut.invoke(Uuid.new(), emptyList())

        verifySuspend(VerifyMode.not) { transactionDaoMock.get(any()) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should update transaction project when no splits`() = runTest {
        val projectId = Uuid.new()
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(projectId, listOf(Uuid.new()))

        assertEquals(projectId, transaction.projectId)
        verifySuspend { transactionDaoMock.update(transaction) }
    }

    @Test
    fun `invoke should update each split project when transaction has splits`() = runTest {
        val projectId = Uuid.new()
        val split = Split()
        everySuspend { transactionDaoMock.get(any()) } returns Transaction()
        everySuspend { transactionDaoMock.hasSplits(any()) } returns true
        everySuspend { transactionDaoMock.getSplits(any()) } returns listOf(split)

        sut.invoke(projectId, listOf(Uuid.new()))

        assertEquals(projectId, split.projectId)
        verifySuspend { transactionDaoMock.update(split) }
        verifySuspend(VerifyMode.not) { transactionDaoMock.update(any<Transaction>()) }
    }

    @Test
    fun `invoke should clear project when null is given`() = runTest {
        val transaction = Transaction()
        everySuspend { transactionDaoMock.get(any()) } returns transaction

        sut.invoke(null, listOf(Uuid.new()))

        assertEquals(null, transaction.projectId)
        verifySuspend { transactionDaoMock.update(transaction) }
    }
}
