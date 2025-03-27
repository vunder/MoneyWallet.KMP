package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import java.text.NumberFormat
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CreditCardDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: CreditCardDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {
        daoMock = mockk<AccountDao> {
            coEvery { getConfirmedBalance(any<Uuid>()) } returns flowOf(BigDecimal.ZERO)
            coEvery { getBalance(any<Uuid>()) } returns BigDecimal.ZERO
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            coEvery { accountDao } returns daoMock
        }

        timeServiceMock = mockk<TimeService>(relaxed = true)

        sut = CreditCardDetailsUseCase(
            MoneyWalletDatabase(dbMock),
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
        coEvery {
            daoMock.getIncomesBetween(any<Uuid>(), any<LocalDateTime>(), any<LocalDateTime>())
        } returns BigDecimal.fromInt(+5_700)
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=3"

        val details = sut(account, currency)
        assertEquals(
            "$${NumberFormat.getInstance().format(-4300)}",
            details.firstOrNull { it.first == "statement_debt" }?.second
        )
    }
}
