package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import io.github.koalaplot.core.util.toString
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class DebitCardDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor
    private lateinit var sut: DebitCardDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "!", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {

        daoMock = mock()
        every { daoMock.getConfirmedBalance(any()) } returns flowOf(BigDecimal.ZERO)

        val databaseMock = mock<IMoneyWalletDatabase> {
            everySuspend { accountDao } returns daoMock
        }
        platformMock = mock {
            every {
                formatNumber(
                    any(),
                    any()
                )
            } calls { (value: Double, _: Int) -> value.toString(0) }
        }
        transactionPreferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }

        sut = DebitCardDetailsUseCase(databaseMock, platformMock, transactionPreferencesMock)
    }

    @Test
    fun should_add_confirmed_balance() = runTest {
        every { daoMock.getConfirmedBalance(any()) } returns flowOf(BigDecimal.fromInt(17))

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
