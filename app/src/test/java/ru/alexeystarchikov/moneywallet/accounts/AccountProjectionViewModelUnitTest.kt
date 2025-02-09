package ru.alexeystarchikov.moneywallet.accounts

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import ru.alexeystarchikov.moneywallet.accounts.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AccountProjectionViewModelUnitTest {
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var historyDaoMock: HistoryScheduledTransactionDao
    private lateinit var transactionPreferenceAccessor: TransactionPreferenceAccessor
    private lateinit var memoProcessor: MemoProcessor

    private lateinit var sut: AccountProjectionViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        transactionPreferenceAccessor = mockk {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("")
            every { timeFormat } returns ""
            every { showTimeFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields(0))
        }
        memoProcessor = mockk {
            every { processTemplates(any<String>(), any<LocalDateTime>()) } answers { firstArg() }
        }

        scheduleDaoMock = mockk {
            every { getProjectionFlow(any<Uuid>()) } returns flowOf(emptyList())
        }
        accountDaoMock = mockk {
            every { getBalanceBeforeDate(any<Uuid>(), any<LocalDateTime>()) } returns flowOf(
                BigDecimal.ONE
            )
        }
        currencyDaoMock = mockk {
            every { getForAccountFlow(any<Uuid>()) } returns flowOf(Currency.UNKNOWN)
        }
        historyDaoMock = mockk {
            every { getLastHistory(any<Uuid>()) } returns flowOf(null)
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { accountDao } returns accountDaoMock
            every { currencyDao } returns currencyDaoMock
            every { historyScheduledTransactionDao } returns historyDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = AccountProjectionViewModel(databaseMock, transactionPreferenceAccessor, memoProcessor)
    }

    @ParameterizedTest
    @CsvSource(
        "1, 2",
        "2, 3",
        "11, 12",
        "12, 24",
        "13, 36",
        "16, 72",
        "20, 120"
    )
    fun `projection should have projection count`(factor: Float, count: Int) = runTest {
        every { scheduleDaoMock.getProjectionFlow(any<Uuid>()) } returns flowOf(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        type = ScheduleType.EveryDay,
                        nextPayDate = currentLocalDateTime()
                    ),
                    currencyID = Uuid.new(),
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        sut.setAccountId(Uuid.new())
        sut.setFactor(factor)

        val result = sut.projection.drop(1).first()

        Assertions.assertEquals(count, result.size)
    }

    companion object {
        val FactorAndMonths = listOf(16f to 72)
    }
}