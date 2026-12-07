package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestResult
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountInterestParameters
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class BankAccountDetailsUseCaseUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var getUseCaseMock: GetAccountInterestInfoUseCase
    private lateinit var calculateUseCaseMock: CalculateInterestUseCase
    private lateinit var timeServiceMock: TimeService
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor
    private lateinit var sut: BankAccountDetailsUseCase

    private val account = Account(id = Uuid.random(), balance = BigDecimal.zero())
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true)

    @BeforeTest
    fun setup() {
        accountDaoMock = mock {
            every { getConfirmedBalance(any()) } returns flowOf(BigDecimal.zero())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
        }

        getUseCaseMock = mock()
        calculateUseCaseMock = mock()
        timeServiceMock = mock()
        platformMock = mock {
            every {
                formatNumber(
                    any(),
                    any()
                )
            } calls { (value: Double, _: Int?) -> value.format(0) }
        }
        transactionPreferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        sut = BankAccountDetailsUseCase(
            database = databaseMock,
            getAccountInterestInfoUseCase = getUseCaseMock,
            calculateInterestUseCase = calculateUseCaseMock,
            timeService = timeServiceMock,
            platform = platformMock,
            transactionPreferences = transactionPreferencesMock
        )
    }

    @Test
    fun `should not call use-cases when no interest rate`() = runTest {
        sut.invoke(account, currency)

        verifySuspend(VerifyMode.not) {
            getUseCaseMock.invoke(any())
            calculateUseCaseMock.invoke(any(), any(), any(), any())
        }
    }

    @Test
    fun `should not call use-cases when interest rate is empty`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}="

        sut.invoke(account, currency)

        verifySuspend(VerifyMode.not) {
            getUseCaseMock.invoke(any())
            calculateUseCaseMock.invoke(any(), any(), any(), any())
        }
    }

    @Test
    fun `should not call use-cases when interest rate is zero`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}=0"

        sut.invoke(account, currency)

        verifySuspend(VerifyMode.not) {
            getUseCaseMock.invoke(any())
            calculateUseCaseMock.invoke(any(), any(), any(), any())
        }
    }

    @Test
    fun `should get account's interest info`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}=1"
        everySuspend { getUseCaseMock.invoke(any()) } returns AccountInterestParameters(
            null,
            null,
            null,
            null
        )
        everySuspend {
            calculateUseCaseMock.invoke(
                any(),
                any(),
                any(),
                any()
            )
        } returns InterestResult(BigDecimal.zero(), BigDecimal.zero(), 0)
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 2, 2)

        sut.invoke(account, currency)

        verifySuspend(VerifyMode.exactly(1)) {
            getUseCaseMock.invoke(account.id)
        }
    }
}
