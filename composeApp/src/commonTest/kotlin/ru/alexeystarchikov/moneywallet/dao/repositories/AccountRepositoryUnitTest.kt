package ru.alexeystarchikov.moneywallet.dao.repositories

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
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
        accountDaoMock = mock<AccountDao> {
            everySuspend { update(any<Account>()) } returns Unit
        }

        sut = AccountRepository(accountDaoMock)
    }

    @Test
    fun allWithCurrencyAndBalance_shouldUpdateBalance() = runTest {
        everySuspend { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal.fromInt(2)
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(name = "b1", balance = null),
                Account(name = "b2", balance = BigDecimal.fromInt(15))
            ),
            emptyList()
        )

        sut.allWithBalance.firstOrNull()

        verifySuspend(VerifyMode.exactly(1)) {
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

        verifySuspend(VerifyMode.exactly(0)) {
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
        everySuspend { accountDaoMock.getBalance(any<Uuid>()) } returns BigDecimal.fromInt(1)

        sut.groupsWithDetails.first()

        verifySuspend(VerifyMode.exactly(1)) {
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
        verifySuspend(VerifyMode.exactly(0)) {
            accountDaoMock.getBalance(any<Uuid>())
            accountDaoMock.update(any<Account>())
        }
    }
}
