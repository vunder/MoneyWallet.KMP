package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CreditCardDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: CreditCardDetailsUseCase
    private val account = Account(balance = BigDecimal.zero())
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {
        daoMock = mock<AccountDao> {
            everySuspend { getConfirmedBalance(any<Uuid>()) } returns flowOf(BigDecimal.ZERO)
            everySuspend { getBalance(any<Uuid>()) } returns BigDecimal.ZERO
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            everySuspend { accountDao } returns daoMock
        }

        timeServiceMock = mock<TimeService>(MockMode.autofill)

        sut = CreditCardDetailsUseCase(
            databaseMock,
            timeServiceMock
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
        every {
            daoMock.getBalanceBeforeDate(
                any<Uuid>(),
                any<LocalDateTime>()
            )
        } returns flowOf(BigDecimal.fromInt(-10_000))
        everySuspend {
            daoMock.getIncomesBetween(any<Uuid>(), any<LocalDateTime>(), any<LocalDateTime>())
        } returns BigDecimal.fromInt(+5_700)
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=3"

        val details = sut(account, currency)
        assertEquals(
            "$-4,300",
            details.firstOrNull { it.first == "statement_debt" }?.second
        )
    }
}
