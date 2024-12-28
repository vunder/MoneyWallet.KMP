package ru.alexeystarchikov.moneywallet.dao.repositories

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AccountRepositoryUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountRepository

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDaoMock = mockk<AccountDao> {
            every { update(any<Account>()) } returns Unit
        }

        sut = AccountRepository(accountDaoMock)
    }

    @Test
    fun allWithCurrencyAndBalance_shouldUpdateBalance() = runTest {
        every { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal(2)
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(name = "b1", balance = null),
                Account(name = "b2", balance = BigDecimal(15))
            ),
            emptyList()
        )

        sut.allWithBalance.firstOrNull()

        verify(exactly = 1) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    fun allWithCurrencyAndBalance_shouldReturnBalance() = runTest {
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(name = "a1", balance = BigDecimal(7)),
                Account(name = "a2", balance = BigDecimal(9))
            )
        )

        val accounts = sut.allWithBalance.first()

        Assertions.assertTrue(accounts.isNotEmpty())
        Assertions.assertEquals(BigDecimal(7), accounts[0].balance)
        Assertions.assertEquals(BigDecimal(9), accounts[1].balance)

        verify(exactly = 0) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    fun accountGroupsFetch_shouldUpdateNullBalance() = runTest {
        every { accountDaoMock.groupsWithDetails() } returns flowOf(
            listOf(
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a1", balance = null))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a2", balance = BigDecimal(15)))
                    pairs = emptyList()
                }
            ),
            emptyList()
        )
        every { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal(1)

        sut.groupsWithDetails.first()

        verify(exactly = 1) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    fun accountGroupsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        every { accountDaoMock.groupsWithDetails() } returns flowOf(
            listOf(
                AccountGroupDetails().apply {
                    accountsGroup = AccountsGroup()
                    accounts = listOf(Account(name = "ag1", balance = BigDecimal(1)))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accountsGroup = AccountsGroup()
                    accounts = listOf(Account(name = "ag2", balance = BigDecimal(2)))
                    pairs = emptyList()
                }
            )
        )

        val groups = sut.groupsWithDetails.first()

        Assertions.assertEquals(
            BigDecimal(1),
            groups[0].accounts[0].balance,
            "First account has wrong balance"
        )
        Assertions.assertEquals(
            BigDecimal(2),
            groups[1].accounts[0].balance,
            "Second account has wrong balance"
        )
        verify(exactly = 0) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }
}
