package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class DebitCardDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var sut: DebitCardDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "!", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {

        daoMock = mockk<AccountDao>()
        every { daoMock.getConfirmedBalance(any<Uuid>()) } returns flowOf(BigDecimal.ZERO)

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        coEvery { dbMock.accountDao } returns daoMock

        sut = DebitCardDetailsUseCase(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun should_add_confirmed_balance() = runTest {
        every { daoMock.getConfirmedBalance(any<Uuid>()) } returns flowOf(BigDecimal.fromInt(17))

        val result = sut(account, currency)

        verify { daoMock.getConfirmedBalance(account.id) }
        assertEquals("!17", result.find { it.first == "confirmed_balance" }?.second)
    }

    @Test
    fun should_not_add_overdraft() = runTest {
        val result = sut(account, currency)

        verify { daoMock.getConfirmedBalance(account.id) }
        assertNull(result.find { it.first == "debit_card_overdraft" })
    }

    @Test
    fun should_add_overdraft() = runTest {
        account.additionalInfo = Account.OVERDRAFT_INFO + "=100"

        val result = sut(account, currency)

        verify { daoMock.getConfirmedBalance(account.id) }
        assertEquals("!100", result.find { it.first == "debit_card_overdraft" }?.second)
    }

    @Test
    fun should_add_available_balance() = runTest {
        account.additionalInfo = Account.OVERDRAFT_INFO + "=100"
        account.balance = BigDecimal.ONE

        val result = sut(account, currency)

        verify { daoMock.getConfirmedBalance(account.id) }
        assertEquals("!101", result.find { it.first == "debit_card_available_balance" }?.second)
    }
}
