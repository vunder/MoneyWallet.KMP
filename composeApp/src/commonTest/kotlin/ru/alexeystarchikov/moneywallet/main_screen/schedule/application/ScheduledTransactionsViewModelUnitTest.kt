package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid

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
        scheduleDaoMock = mockk(relaxed = true) {
            every { getScheduleDetails() } returns scheduleDetailsFlow
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { accountDao } returns mockk {
                every { all } returns flowOf(emptyList())
            }
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { currencyRateDao } returns mockk() {
                every { latestRates() } returns latestRatesFlow
            }
            every { currencyDao } returns mockk {
                every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN.apply {
                    isMain = true
                }))
            }
        }
        val databaseMock = spyk(MoneyWalletDatabase(dbMock)) {
            coEvery { runInTransaction(any()) } coAnswers { firstArg<suspend () -> Unit>()() }
        }

        transactionPrefsAccessorMock = mockk {
            every { preserveDecimalsFlow } returns flowOf(true)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
            every { dateFormatFlow } returns flowOf("dd.MM")
        }

        timeServiceMock = mockk()
        platformMock = mockk {
            every { firstDayOfWeek } returns 1
        }

        sut = ScheduledTransactionsViewModel(
            databaseMock,
            confirmationsPreferenceAccessor = mockk(relaxed = true),
            transactionPrefsAccessor = transactionPrefsAccessorMock,
            memoProcessor = mockk(relaxed = true),
            overdueCalculator = mockk(relaxed = true),
            timeService = timeServiceMock,
            platform = platformMock
        )
    }

    @Test
    fun `delete should get item to delete`() = runTest {
        val id = Uuid.random()

        sut.delete(id).join()

        coVerify { scheduleDaoMock.get(id) }
    }

    @Test
    fun `delete should delete schedule and splits`() {
        val schedule = ScheduledTransaction(
            id = Uuid.random()
        )
        val splits = listOf(
            ScheduledSplit(),
            ScheduledSplit()
        )
        coEvery { scheduleDaoMock.get(any<Uuid>()) } returns schedule
        coEvery { scheduleDaoMock.getSplits(any<Uuid>()) } returns splits

        sut.delete(schedule.id)

        coVerify {
            scheduleDaoMock.remove(schedule)
            scheduleDaoMock.removeSplits(schedule.id)
        }
    }

    @Test
    fun `skip should get item`() = runTest {
        val id = Uuid.random()

        sut.skip(id).join()

        coVerify { scheduleDaoMock.get(id) }
    }

    @Test
    fun `scheduleGroups should have 'expired' group`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ExpiredGroup>(result[0])
    }

    @Test
    fun `scheduleGroups should have 'this week' group with today`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisWeekGroup>(result[0])
    }

    @Test
    fun `scheduleGroups should have 'this week' group with tomorrow`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisWeekGroup>(result[0])
    }

    @Test
    fun `scheduleGroups should have 'this month' when FDOW=SUNDAY and transaction is on Sunday`() =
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

            val result = sut.scheduleGroups.first()

            assertEquals(1, result.size)
            assertIs<ScheduleGroup.ThisMonthGroup>(result[0])
        }

    @Test
    fun `scheduleGroups should have 'this month' group`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.ThisMonthGroup>(result[0])
    }

    @Test
    fun `scheduleGroups should have 'next month' group`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.NextMonthGroup>(result[0])
    }

    @Test
    fun `scheduleGroups should have 'later' group`() = runTest {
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

        val result = sut.scheduleGroups.first()

        assertEquals(1, result.size)
        assertIs<ScheduleGroup.LaterGroup>(result[0])
    }
}