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
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class ChangeTagsUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var tagDaoMock: TagDao
    private lateinit var sut: ChangeTagsUseCase

    @BeforeTest
    fun setup() {
        transactionDaoMock = mock {
            everySuspend { getLocation(any()) } returns null
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { get(any()) } returns Transaction()
        }
        accountDaoMock = mock {
            everySuspend { get(any()) } returns Account()
        }
        tagDaoMock = mock {
            everySuspend { getTags(any()) } returns emptyList()
            everySuspend { clear(any()) } returns Unit
            everySuspend { addTransactionTag(any(), any(), any()) } returns Unit
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
            every { tagDao } returns tagDaoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }
        sut = ChangeTagsUseCase(databaseMock)
    }

    @Test
    fun `invoke should not call tag DAO when transaction list is empty`() = runTest {
        sut.invoke(listOf("food"), emptyList())

        verifySuspend(VerifyMode.not) { tagDaoMock.clear(any()) }
        verifySuspend(VerifyMode.not) { tagDaoMock.addTransactionTag(any(), any(), any()) }
    }

    @Test
    fun `invoke should clear old tags and add new ones`() = runTest {
        sut.invoke(listOf("food", "transport"), listOf(Uuid.new()))

        verifySuspend { tagDaoMock.clear(any()) }
        verifySuspend(VerifyMode.exactly(2)) { tagDaoMock.addTransactionTag(any(), any(), any()) }
    }

    @Test
    fun `invoke should only clear when new tags list is empty`() = runTest {
        sut.invoke(emptyList(), listOf(Uuid.new()))

        verifySuspend { tagDaoMock.clear(any()) }
        verifySuspend(VerifyMode.not) { tagDaoMock.addTransactionTag(any(), any(), any()) }
    }

    @Test
    fun `invoke should clear and re-tag each transaction in the list`() = runTest {
        sut.invoke(listOf("food"), (1..3).map { Uuid.new() })

        verifySuspend(VerifyMode.exactly(3)) { tagDaoMock.clear(any()) }
        verifySuspend(VerifyMode.exactly(3)) { tagDaoMock.addTransactionTag(any(), any(), any()) }
    }
}
