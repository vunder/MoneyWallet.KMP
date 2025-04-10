package ru.alexeystarchikov.moneywallet.transactions.application

import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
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
        transactionDaoMock = mockk {
            coEvery { getLocation(any<Uuid>()) } returns null
            coEvery { getSplits(any<Uuid>()) } returns emptyList()
            coJustRun { remove(any<Transaction>()) }
        }
        accountDaoMock = mockk {
            coEvery { get(any<Uuid>()) } returns Account()
            coJustRun { updateAccountsBalance() }
        }

        val databaseMock = mockk<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
            every { tagDao } returns mockk {
                coEvery { getTags(any<Uuid>()) } returns emptyList()
            }
            coEvery { runInTransaction(any<suspend () -> Unit>()) } coAnswers { firstArg<suspend () -> Unit>().invoke() }
        }

        sut = DeleteTransactionsUseCase(databaseMock)
    }

    @Test
    fun `invoke should not get transactions and update balance when list is empty`() {
        coVerify(exactly = 0) {
            transactionDaoMock.get(any<Uuid>())
            transactionDaoMock.remove(any<Transaction>())
            accountDaoMock.updateAccountsBalance()
        }
    }

    @Test
    fun `invoke should get transactions`() = runTest {
        coEvery { transactionDaoMock.get(any<Uuid>()) } returns Transaction()

        sut.invoke((1..4).map { Uuid.new() })

        coVerify(exactly = 4) { transactionDaoMock.get(any()) }
    }

    @Test
    fun `invoke should remove transactions from dao`() = runTest {
        val transactions = listOf(
            Transaction(),
            Transaction(),
            Transaction(),
            Transaction()
        )
        coEvery { transactionDaoMock.get(any<Uuid>()) } returnsMany (transactions)

        sut.invoke((1..4).map { Uuid.new() })

        coVerify(exactly = 4) {
            transactionDaoMock.remove(match<Transaction> {
                transactions.contains(
                    it
                )
            })
        }
    }

    @Test
    fun `invoke update account balance`() = runTest {
        coEvery { transactionDaoMock.get(any<Uuid>()) } returns Transaction()

        sut.invoke((1..4).map { Uuid.new() })

        coVerify { accountDaoMock.updateAccountsBalance() }
    }
}