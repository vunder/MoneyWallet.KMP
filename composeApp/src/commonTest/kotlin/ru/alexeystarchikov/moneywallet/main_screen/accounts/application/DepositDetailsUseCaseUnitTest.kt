package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTier
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DepositDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor
    private lateinit var sut: DepositDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true)

    @BeforeTest
    fun setup() {
        daoMock = mock()
        everySuspend { daoMock.getBalance(any()) } returns BigDecimal.ZERO

        val dbMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            everySuspend { accountDao } returns daoMock
        }

        timeServiceMock = mock {
            every { getLocalDateTime() } returns LocalDateTime(2025, 3, 27, 12, 16)
            every { timeAgo(any<LocalDateTime>()) } returns ""
        }
        platformMock = mock {
            every {
                formatNumber(
                    any(),
                    any()
                )
            } calls { (value: Double, digits: Int?) -> value.format(digits ?: 0) }
        }
        transactionPreferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }

        sut = DepositDetailsUseCase(
            dbMock,
            timeServiceMock,
            platformMock,
            transactionPreferencesMock
        )
    }

    @Test
    fun `mapAdditionalDetails should calculate interest`() = runTest {
        // Balance: 5000
        // Period: 30 days
        // InterestRate: 10%

        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(5000)
//        Mockito.`when`(daoMock.getBalance(any(Uuid::class.java)))
//            .thenReturn(account.balance)

        val details = sut(account, currency)

        assertEquals(
            "$" + 41.67.format(currency.digits),
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
    }

    @Test
    fun `mapAdditionalDetails should use tiered rate for the current balance`() = runTest {
        // 10% up to 1000, 0% above -> 100 per year on 5000 = 2% effective; 1 month -> 8.33
        account.additionalInfo = InterestTiers(listOf(InterestTier(0.0, 10.0), InterestTier(1000.0, 0.0))).writeToAdditionalInfo(
            "${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        )
        account.balance = BigDecimal.fromInt(5000)

        val details = sut(account, currency)

        assertEquals("10% / 0%", details.firstOrNull { it.first == "interest_rate" }?.second)
        assertEquals(
            "$" + 8.33.format(currency.digits),
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
    }

    @Test
    fun `mapAdditionalDetails should skip interest without rate`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}=0&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(5000)

        val keys = sut(account, currency).map { it.first }

        assertTrue("interest_rate" !in keys && "possible_interest" !in keys, "keys: $keys")
    }

    @Test
    fun `mapAdditionalDetails should skip interest when end date is not after start`() = runTest {
        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-30 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(5000)

        val keys = sut(account, currency).map { it.first }

        assertTrue("interest_rate" !in keys && "possible_interest" !in keys, "keys: $keys")
    }

    @Test
    fun `mapAdditionalDetails should read balance from database when account has none`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = null
        everySuspend { daoMock.getBalance(any()) } returns BigDecimal.fromInt(5000)

        val details = sut(account, currency)

        assertEquals(
            "$" + 41.67.format(currency.digits),
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
    }

    @Test
    fun `mapAdditionalDetails should show rate but no possible interest for non-positive balance`() = runTest {
        account.additionalInfo = "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(-100)

        val keys = sut(account, currency).map { it.first }

        assertTrue("interest_rate" in keys, "keys: $keys")
        assertTrue("possible_interest" !in keys, "keys: $keys")
    }

    @Test
    fun `mapAdditionalDetails should add interest_after from the service`() = runTest {
        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(5000)
        every { timeServiceMock.timeAgo(any<LocalDateTime>()) } returns "foo"

        val details = sut(account, currency)

        assertEquals(
            "foo",
            details.firstOrNull { it.first == "interest_after" }?.second
        )
    }

    @Test
    fun `mapAdditionalDetails call timeAgo from the account's info`() = runTest {
        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.fromInt(5000)

        sut(account, currency)

        verify { timeServiceMock.timeAgo(LocalDateTime(2022, 11, 30, 0, 0)) }
    }
}
