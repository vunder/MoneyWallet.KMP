package ru.alexeystarchikov.moneywallet.dao.repositories

import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AccountRepositoryUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountRepository

    @BeforeTest
    fun setup() {
        accountDaoMock = mockk<AccountDao> {
            coJustRun { update(any<Account>()) }
        }

        sut = AccountRepository(accountDaoMock)
    }

    @Test
    fun allWithCurrencyAndBalance_shouldUpdateBalance() = runTest {
        coEvery { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal.fromInt(2)
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(name = "b1", balance = null),
                Account(name = "b2", balance = BigDecimal.fromInt(15))
            ),
            emptyList()
        )

        sut.allWithBalance.firstOrNull()

        coVerify(exactly = 1) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    fun allWithCurrencyAndBalance_shouldReturnBalance() = runTest {
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(name = "a1", balance = BigDecimal.fromInt(7)),
                Account(name = "a2", balance = BigDecimal.fromInt(9))
            )
        )

        val accounts = sut.allWithBalance.first()

        assertTrue(accounts.isNotEmpty())
        assertEquals(BigDecimal.fromInt(7), accounts[0].balance)
        assertEquals(BigDecimal.fromInt(9), accounts[1].balance)

        coVerify(exactly = 0) {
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
                    accounts = listOf(Account(name = "a2", balance = BigDecimal.fromInt(15)))
                    pairs = emptyList()
                }
            ),
            emptyList()
        )
        coEvery { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal.fromInt(1)

        sut.groupsWithDetails.first()

        coVerify(exactly = 1) {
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
                    accounts = listOf(Account(name = "ag1", balance = BigDecimal.fromInt(1)))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accountsGroup = AccountsGroup()
                    accounts = listOf(Account(name = "ag2", balance = BigDecimal.fromInt(2)))
                    pairs = emptyList()
                }
            )
        )

        val groups = sut.groupsWithDetails.first()

        assertEquals(
            BigDecimal.fromInt(1),
            groups[0].accounts[0].balance,
            "First account has wrong balance"
        )
        assertEquals(
            BigDecimal.fromInt(2),
            groups[1].accounts[0].balance,
            "Second account has wrong balance"
        )
        coVerify(exactly = 0) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }
}
