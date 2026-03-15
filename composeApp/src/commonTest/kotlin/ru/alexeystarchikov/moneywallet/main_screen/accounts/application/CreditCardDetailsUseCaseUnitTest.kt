package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import io.github.koalaplot.core.util.toString
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CreditCardDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor
    private lateinit var sut: CreditCardDetailsUseCase
    private val account = Account(balance = BigDecimal.zero())
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {
        daoMock = mock {
            everySuspend { getConfirmedBalance(any()) } returns flowOf(BigDecimal.ZERO)
            everySuspend { getBalance(any()) } returns BigDecimal.ZERO
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            everySuspend { accountDao } returns daoMock
        }

        timeServiceMock = mock(MockMode.autofill)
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

        sut = CreditCardDetailsUseCase(
            databaseMock,
            timeServiceMock,
            platformMock,
            transactionPreferencesMock
        )
    }

    @Test
    fun mapAdditionalDetails_shouldHaveNoGraceInformation_whenGracePeriodIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=0&" + Account.GRACE_PERIOD_DAY + "=10"

        val details = sut(account, currency)
        assertEquals(0, details.count { it.first == "grace_period" })
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveGraceInformation_whenGraceDayIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=0"

        val details = sut(account, currency)
        assertEquals(0, details.count { it.first == "grace_period" })
    }

    @Test
    fun mapAdditionalDetails_shouldCalculateStatementDebt() = runTest {
        // Today: 15.11
        // StatementDay: 3
        // GracePeriod: 30
        // StatementBalance: -10.000
        // Incomes after statement: +5.700
        every { timeServiceMock.getLocalDate() } returns LocalDate(2022, 11, 15)
        every { timeServiceMock.getLocalDateTime() } returns LocalDateTime(2022, 11, 15, 0, 0)
        everySuspend {
            daoMock.getBalanceBeforeDate(any(), any())
        } returns BigDecimal.fromInt(-10_000)
        everySuspend {
            daoMock.getIncomesBetween(any(), any(), any())
        } returns BigDecimal.fromInt(+5_700)
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=3"

        val details = sut(account, currency)
        assertEquals(
            "$-4300",
            details.firstOrNull { it.first == "statement_debt" }?.second
        )
    }
}
