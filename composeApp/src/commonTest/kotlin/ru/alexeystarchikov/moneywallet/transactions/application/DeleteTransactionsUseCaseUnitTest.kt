package ru.alexeystarchikov.moneywallet.transactions.application

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.sequentiallyReturns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matching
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
import kotlin.uuid.Uuid

class DeleteTransactionsUseCaseUnitTest {
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: DeleteTransactionsUseCase

    @BeforeTest
    fun setup() {
        transactionDaoMock = mock {
            everySuspend { getLocation(any<Uuid>()) } returns null
            everySuspend { getSplits(any<Uuid>()) } returns emptyList()
            everySuspend { remove(any<Transaction>()) } returns Unit
        }
        accountDaoMock = mock {
            everySuspend { get(any<Uuid>()) } returns Account()
            everySuspend { updateAccountsBalance() } returns Unit
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
            every { tagDao } returns mock {
                everySuspend { getTags(any<Uuid>()) } returns emptyList()
            }
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }

        sut = DeleteTransactionsUseCase(databaseMock)
    }

    @Test
    fun `invoke should not get transactions and update balance when list is empty`() {
        verifySuspend(VerifyMode.exactly(0)) {
            transactionDaoMock.get(any<Uuid>())
            transactionDaoMock.remove(any<Transaction>())
            accountDaoMock.updateAccountsBalance()
        }
    }

    @Test
    fun `invoke should get transactions`() = runTest {
        everySuspend { transactionDaoMock.get(any<Uuid>()) } returns Transaction()

        sut.invoke((1..4).map { Uuid.new() })

        verifySuspend(VerifyMode.exactly(4)) { transactionDaoMock.get(any()) }
    }

    @Test
    fun `invoke should remove transactions from dao`() = runTest {
        val transactions = listOf(
            Transaction(),
            Transaction(),
            Transaction(),
            Transaction()
        )
        everySuspend { transactionDaoMock.get(any<Uuid>()) } sequentiallyReturns (transactions)

        sut.invoke((1..4).map { Uuid.new() })

        verifySuspend(VerifyMode.exactly(4)) {
            transactionDaoMock.remove(matching<Transaction> { transactions.contains(it) })
        }
    }

    @Test
    fun `invoke update account balance`() = runTest {
        everySuspend { transactionDaoMock.get(any<Uuid>()) } returns Transaction()

        sut.invoke((1..4).map { Uuid.new() })

        verifySuspend { accountDaoMock.updateAccountsBalance() }
    }
}