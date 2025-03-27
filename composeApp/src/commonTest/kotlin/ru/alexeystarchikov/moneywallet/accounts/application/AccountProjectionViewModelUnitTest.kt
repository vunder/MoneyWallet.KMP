package ru.alexeystarchikov.moneywallet.accounts.application

import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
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
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.*
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountProjectionViewModelUnitTest {
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var historyDaoMock: HistoryScheduledTransactionDao
    private lateinit var transactionPreferenceAccessor: TransactionPreferenceAccessor
    private lateinit var memoProcessor: MemoProcessor

    private lateinit var sut: AccountProjectionViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        transactionPreferenceAccessor = mockk {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("")
            every { timeFormat } returns ""
            every { showTimeFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields(0))
        }
        memoProcessor = mockk {
            coEvery { processTemplates(any<String>(), any<LocalDateTime>()) } answers { firstArg() }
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
            coEvery { getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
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

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `projection should have projection count`() = runTest {
        listOf(
            Pair(1f, 2),
            Pair(2f, 3),
            Pair(11f, 12),
            Pair(12f, 24),
            Pair(13f, 36),
            Pair(16f, 72),
            Pair(20f, 120)
        ).forEach { (factor, count) ->
            clearMocks(scheduleDaoMock)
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

            assertEquals(count, result.size)
        }
    }
}