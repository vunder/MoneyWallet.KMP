package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.ScheduleType

class ScheduledTransactionsViewModelUnitTest {
    private val scheduleDetailsFlow = MutableSharedFlow<List<ScheduleDetails>>(1)
    private val latestRatesFlow = MutableSharedFlow<List<CurrencyRate>>(1)
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var timeServiceMock: TimeService
    private lateinit var platformMock: Platform

    private lateinit var sut: ScheduledTransactionsViewModel

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mock {
            everySuspend { get(any()) } returns null
            everySuspend { getOther(any()) } returns null
            every { getScheduleDetails() } returns scheduleDetailsFlow
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { remove(any<ScheduledTransaction>()) } returns Unit
            everySuspend { remove(any<ScheduledSplit>()) } returns Unit
            everySuspend { removeSplits(any()) } returns Unit
        }

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(
                listOf(
                    Currency.UNKNOWN.apply { isMain = true }
                )
            )
        }
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { historyScheduledTransactionDao } returns mock {
                everySuspend { add(any<HistoryScheduledTransaction>()) } returns Unit
                everySuspend { getLastProcessingDate(any()) } returns null
                everySuspend { add(any<HistoryScheduledSplit>()) } returns Unit
                every { getLastHistory(any()) } returns flowOf(null)
            }
            every { currencyRateDao } returns mock {
                every { latestRates() } returns latestRatesFlow
            }
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
            every { tagDao } returns mock {
                everySuspend { getScheduledTags(any()) } returns emptyList()
            }
        }

        transactionPrefsAccessorMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
            every { dateFormatFlow } returns flowOf("dd.MM")
        }

        timeServiceMock = mock {
            every { getLocalDate() } returns LocalDate(2025, 3, 25)
        }
        platformMock = mock {
            every { firstDayOfWeek } returns 1
            every { formatNumber(any(), any()) } returns ""
        }

        val scheduleOverdueCalculatorMock = mock<ScheduleOverdueCalculator> {
            every { invoke(any(), any()) } returns ScheduleOverdue.Today
        }
        sut = ScheduledTransactionsViewModel(
            databaseMock,
            confirmationsPreferenceAccessor = mock(MockMode.autofill) {
                every { scheduledTransactionExecutionFlow } returns flowOf()
            },
            transactionPrefsAccessor = transactionPrefsAccessorMock,
            memoProcessor = mock(MockMode.autofill),
            overdueCalculator = scheduleOverdueCalculatorMock,
            timeService = timeServiceMock,
            platform = platformMock
        )
    }

    @Test
    fun `delete should get item to delete`() = runTest {
        val id = Uuid.random()

        sut.delete(id).join()

        verifySuspend { scheduleDaoMock.get(id) }
    }

    @Test
    fun `delete should delete schedule and splits`() = runTest {
        val schedule = ScheduledTransaction(
            id = Uuid.random()
        )
        val splits = listOf(
            ScheduledSplit(),
            ScheduledSplit()
        )
        everySuspend { scheduleDaoMock.get(any<Uuid>()) } returns schedule
        everySuspend { scheduleDaoMock.getSplits(any<Uuid>()) } returns splits

        sut.delete(schedule.id).join()

        verifySuspend {
            scheduleDaoMock.remove(schedule)
            scheduleDaoMock.removeSplits(schedule.id)
        }
    }

    @Test
    fun `skip should get item`() = runTest {
        val id = Uuid.random()

        sut.skip(id, 1).join()

        verifySuspend { scheduleDaoMock.get(id) }
    }

    @Test
    fun `nextSevenDays expands occurrences and groups overdue and skips transfers in the sum`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        val daily = ScheduledTransaction(id = Uuid.random(), type = ScheduleType.EveryDay, amount = BigDecimal.fromInt(-100),
            date = LocalDateTime(2025, 3, 23, 0, 0), nextPayDate = LocalDateTime(2025, 3, 23, 0, 0))
        val transfer = ScheduledTransaction(id = Uuid.random(), type = ScheduleType.EveryWeek, amount = BigDecimal.fromInt(-500),
            date = LocalDateTime(2025, 3, 26, 0, 0), nextPayDate = LocalDateTime(2025, 3, 26, 0, 0), otherTransactionId = Uuid.random())
        scheduleDetailsFlow.emit(listOf(daily, transfer).map {
            ScheduleDetails(transaction = it, currencyID = Currency.UNKNOWN.id, currency = Currency.UNKNOWN, tags = emptyList())
        })
        latestRatesFlow.emit(listOf(CurrencyRate(parentCurrencyId = Currency.UNKNOWN.id, rate = 2.0)))

        val result = sut.nextSevenDaysSource.first()

        assertEquals(1, result.overdue.size)
        assertEquals(2, result.overdue.single().missed)
        assertEquals(true, result.overdue.single().isNearest)
        assertEquals(8, result.upcoming.size)
        assertEquals(listOf(transfer.id), result.upcoming.filter { it.isNearest }.map { it.model.id })
        assertEquals(BigDecimal.fromInt(-1400), result.total)
        assertEquals(BigDecimal.fromInt(-400), result.overdueTotal)
    }

    @Test
    fun `scheduleGroupsSource should have 'expired' group`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 3, 24, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ExpiredGroup>(result[0])
    }

    @Test
    fun `scheduleGroupsSource should have 'this week' group with today`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 3, 25, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisWeekGroup>(result[0])
    }

    @Test
    fun `scheduleGroupsSource should have 'this week' group with tomorrow`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 3, 26, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisWeekGroup>(result[0])
    }

    @Test
    fun `scheduleGroupsSource should have 'this month' when FDOW=SUNDAY and transaction is on Sunday`() =
        runTest {
            every { platformMock.firstDayOfWeek } returns 7
            every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
            scheduleDetailsFlow.emit(
                listOf(
                    ScheduleDetails(
                        transaction = ScheduledTransaction(
                            nextPayDate = LocalDateTime(2025, 3, 30, 0, 0)
                        ),
                        currencyID = Currency.UNKNOWN.id,
                        currency = Currency.UNKNOWN,
                        tags = emptyList()
                    )
                )
            )
            latestRatesFlow.emit(
                listOf(
                    CurrencyRate(
                        parentCurrencyId = Currency.UNKNOWN.id,
                        rate = 1.0
                    )
                )
            )

            val result = sut.scheduleGroupsSource.first()

            assertEquals(1, result.size)
            assertIs<ScheduleGroup.ThisMonthGroup>(result[0])
        }

    @Test
    fun `scheduleGroupsSource should have 'this week' for every day of a Sunday-first week`() =
        runTest {
            latestRatesFlow.emit(
                listOf(CurrencyRate(parentCurrencyId = Currency.UNKNOWN.id, rate = 1.0))
            )
            // 0 and 7 are both Sunday; 9-15 March 2025 are Sunday-Saturday
            listOf(0, 7).forEach { sunday ->
                every { platformMock.firstDayOfWeek } returns sunday
                (9..15).forEach { day ->
                    every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, day)
                    listOf(15, 16).forEach { payDay ->
                        scheduleDetailsFlow.emit(
                            listOf(
                                ScheduleDetails(
                                    transaction = ScheduledTransaction(
                                        nextPayDate = LocalDateTime(2025, 3, payDay, 0, 0)
                                    ),
                                    currencyID = Currency.UNKNOWN.id,
                                    currency = Currency.UNKNOWN,
                                    tags = emptyList()
                                )
                            )
                        )
                        val group = sut.scheduleGroupsSource.first().single()
                        if (payDay == 15)
                            assertIs<ScheduleGroup.ThisWeekGroup>(group, "$payDay on $day")
                        else
                            assertIs<ScheduleGroup.ThisMonthGroup>(group, "$payDay on $day")
                    }
                }
            }
        }

    @Test
    fun `scheduleGroupsSource should have 'this month' group`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 3, 31, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisMonthGroup>(result[0])
    }

    @Test
    fun `scheduleGroupsSource should have 'next month' group`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 4, 25, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.NextMonthGroup>(result[0])
    }

    @Test
    fun `scheduleGroupsSource should have 'later' group`() = runTest {
        every { timeServiceMock.getLocalDate() } returns LocalDate(2025, 3, 25)
        scheduleDetailsFlow.emit(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        nextPayDate = LocalDateTime(2025, 5, 25, 0, 0)
                    ),
                    currencyID = Currency.UNKNOWN.id,
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        latestRatesFlow.emit(
            listOf(
                CurrencyRate(
                    parentCurrencyId = Currency.UNKNOWN.id,
                    rate = 1.0
                )
            )
        )

        val result = sut.scheduleGroupsSource.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.LaterGroup>(result[0])
    }
}
