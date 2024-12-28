package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.DepositDetailsUseCase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Calendar
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class DepositDetailsUseCaseUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: DepositDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        daoMock = mockk<AccountDao>()
        coEvery { daoMock.getBalance(any<Uuid>()) } returns BigDecimal.ZERO

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        coEvery { dbMock.accountDao } returns daoMock

        timeServiceMock = mockk<TimeService>()
        every { timeServiceMock.getLocalDateTime() } returns currentLocalDateTime()
        every { timeServiceMock.getLocalDate() } returns currentLocalDateTime().date
        every { timeServiceMock.getCurrent() } returns Calendar.getInstance()

        sut = DepositDetailsUseCase(
            MoneyWalletDatabase(dbMock),
            timeServiceMock
        )
    }

    @Test
    fun mapAdditionalDetails_shouldCalculateInterest() = runTest {
        // Balance: 5000
        // Period: 30 days
        // InterestRate: 10%

        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.valueOf(5000)
//        Mockito.`when`(daoMock.getBalance(any(Uuid::class.java)))
//            .thenReturn(account.balance)

        val details = sut(account, currency)
        Assertions.assertEquals(
            "$${NumberFormat.getInstance().format(41.67)}",
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
    }
}
