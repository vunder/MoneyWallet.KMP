package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DepositDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: DepositDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {
        daoMock = mock<AccountDao>()
        everySuspend { daoMock.getBalance(any<Uuid>()) } returns BigDecimal.ZERO

        val dbMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            everySuspend { accountDao } returns daoMock
        }

        timeServiceMock = mock<TimeService> {
            every { getLocalDateTime() } returns LocalDateTime(2025, 3, 27, 12, 16)
            every { timeAgo(any<LocalDateTime>()) } returns ""
        }

        sut = DepositDetailsUseCase(
            dbMock,
            timeServiceMock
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
            "$41.67",
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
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
