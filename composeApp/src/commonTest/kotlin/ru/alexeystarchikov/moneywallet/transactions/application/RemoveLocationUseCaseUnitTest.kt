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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class RemoveLocationUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: RemoveLocationUseCase

    @BeforeTest
    fun setup() {
        transactionDaoMock = mock {
            everySuspend { hasLocation(any()) } returns false
            everySuspend { getLocation(any()) } returns null
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { get(any()) } returns Transaction()
            everySuspend { removeLocation(any()) } returns Unit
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
        sut = RemoveLocationUseCase(databaseMock)
    }

    @Test
    fun `invoke should return false when list is empty`() = runTest {
        val result = sut.invoke(emptyList())

        assertFalse(result)
        verifySuspend(VerifyMode.not) { transactionDaoMock.removeLocation(any()) }
    }

    @Test
    fun `invoke should return false when transaction has no location`() = runTest {
        everySuspend { transactionDaoMock.hasLocation(any()) } returns false

        val result = sut.invoke(listOf(Uuid.new()))

        assertFalse(result)
        verifySuspend(VerifyMode.not) { transactionDaoMock.removeLocation(any()) }
    }

    @Test
    fun `invoke should remove location and return true when transaction has location`() = runTest {
        everySuspend { transactionDaoMock.hasLocation(any()) } returns true

        val result = sut.invoke(listOf(Uuid.new()))

        assertTrue(result)
        verifySuspend { transactionDaoMock.removeLocation(any()) }
    }

    @Test
    fun `invoke should only remove location for transactions that have one`() = runTest {
        val ids = (1..4).map { Uuid.new() }
        val idsWithLocation = ids.take(2).toSet()
        everySuspend { transactionDaoMock.hasLocation(any()) } returns false
        ids.forEach { id ->
            if (id in idsWithLocation) {
                everySuspend { transactionDaoMock.hasLocation(id) } returns true
            }
        }

        val result = sut.invoke(ids)

        assertTrue(result)
        verifySuspend(VerifyMode.exactly(2)) { transactionDaoMock.removeLocation(any()) }
    }
}
