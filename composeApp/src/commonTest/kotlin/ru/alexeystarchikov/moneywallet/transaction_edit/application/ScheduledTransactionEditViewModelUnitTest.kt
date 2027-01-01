package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.random.Random
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.cancel
import androidx.lifecycle.viewModelScope
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

class ScheduledTransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>

    private val sut: ScheduledTransactionEditViewModel get() = _sut as ScheduledTransactionEditViewModel

    @BeforeTest
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mock {
            every { locations } returns locationsFlow
        }

        everySuspend { scheduledTransactionDaoMock.getSplits(any()) } returns emptyList()
        everySuspend { tagDaoMock.all() } returns emptyList()
        everySuspend { tagDaoMock.getScheduledTags(any()) } returns emptyList()

        _sut = createSut()
    }

    private fun createSut() = ScheduledTransactionEditViewModel(
        savedStateHandle,
        databaseMock,
        transactionPreferenceAccessorMock,
        appPreferenceAccessorMock,
        locationObserverMock,
        categoryUiModelFactoryMock,
        splitDataModelFactoryMock,
        mock(),
        mock(MockMode.autofill),
        mock(),
        mock(),
        fileManagerMock,
        crashLoggerMock
    )

    @Test
    fun `RepeatCount - setRepeatCount should set repeatCount with null when value is zero`() {
        sut.setRepeatCount(0)

        assertNull(savedStateHandle.get<Int?>("schedule-repeat-count"))
    }

    @Test
    fun `RepeatCount - setRepeatCount should set repeatCount with value`() {
        val value = Random.nextInt(0, Int.MAX_VALUE)
        sut.setRepeatCount(value)

        assertEquals(value, savedStateHandle["schedule-repeat-count"])
    }

    @Test
    fun `RepeatPeriod - setRepeatPeriod should set repeatPeriod with null when value is zero`() {
        sut.setRepeatPeriod(0)

        assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
    }

    @Test
    fun `RepeatPeriod - setRepeatPeriod should set repeatPeriod with value`() {
        val value = Random.nextInt(0, Int.MAX_VALUE)
        sut.setRepeatPeriod(value)

        assertEquals(value, savedStateHandle["schedule-repeat-period"])
    }

    @Test
    fun `DaysOfWeek - setDaysOfWeek should set repeatPeriod with null when value is empty`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        sut.setDaysOfWeek(emptyList())

        assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
    }

    @Test
    fun `DaysOfWeek - setDaysOfWeek should set repeatPeriod`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        sut.setDaysOfWeek(listOf(1, 4, 5))

        assertEquals(50, savedStateHandle["schedule-repeat-period"])
    }

    @Test
    fun `DaysOfWeek - daysOfWeek should read from repeatPeriod`() = runTest {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        savedStateHandle["schedule-repeat-period"] = 1 + 2 + 64//0,1,6

        assertContentEquals(
            arrayOf(0, 1, 6).toIntArray(),
            sut.daysOfWeek.first().toIntArray()
        )
    }

    @Test
    fun `DayOfWeek - setDayOfWeek should set repeatPeriod to null with zero value`() {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        sut.setDayOfWeek(0)

        assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
    }

    @Test
    fun `DayOfWeek - setDayOfWeek should set repeatPeriod`() {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        listOf(1, 2, 3, 4, 5, 6).forEach { v ->
            sut.setDayOfWeek(v)

            assertEquals(v, savedStateHandle["schedule-repeat-period"])
        }
    }

    @Test
    fun `DayOfWeek - dayOfWeek should read from repeatPeriod`() = runTest {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        listOf(1, 2, 3, 4, 5, 6).forEach { v ->
            savedStateHandle["schedule-repeat-period"] = v

            assertEquals(v, sut.dayOfWeek.first())
        }
    }

    @Test
    fun `WeekOfMonth - setWeekOfMonth should set repeatPeriod to null with zero value`() {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        sut.setWeekOfMonth(0)

        assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
    }

    @Test
    fun `WeekOfMonth - setWeekOfMonth should set repeatPeriod`() {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        listOf(1, 2, 3, 4, 5, 6).forEach { v ->
            sut.setWeekOfMonth(v)

            assertEquals(v shl 8, savedStateHandle["schedule-repeat-period"])
        }
    }

    @Test
    fun `WeekOfMonth - weekOfMonth should read from repeatPeriod`() = runTest {
        sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        listOf(1, 2, 3, 4, 5, 6).forEach { v ->
            savedStateHandle["schedule-repeat-period"] = v shl 8

            val e = sut.weekOfMonth.first()
            assertEquals(v, e)
        }
    }

    @Test
    fun `IsScheduleCorrect - should be false with EveryDaysOfWeek without any day of week`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        assertFalse(sut.isScheduleCorrect())
    }

    @Test
    fun `IsScheduleCorrect - should be false with EveryDaysOfWeek and empty day of week selection`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        sut.setDaysOfWeek(emptyList())

        assertFalse(sut.isScheduleCorrect())
    }

    @Test
    fun `IsScheduleCorrect - should be correct for EveryDaysOfWeek with any day of week`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        listOf(0, 1, 2, 3, 4, 5, 6).forEach { dayOfWeek ->
            sut.setDaysOfWeek(listOf(dayOfWeek))

            assertTrue(sut.isScheduleCorrect())
        }
    }

    @Test
    fun `IsScheduleCorrect - should be true for recurrence without period`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        listOf(
            ScheduleType.Once,
            ScheduleType.EveryDay,
            ScheduleType.EveryWeek,
            ScheduleType.EveryMonth,
            ScheduleType.LastDayOfEveryMonth,
            ScheduleType.EveryYear,
            ScheduleType.EverySomeDayOfWeekOfMonth,
            ScheduleType.EveryFirstBankingDayOfMonth,
            ScheduleType.EveryLastBankingDayOfMonth
        ).forEach { type ->
            sut.setScheduleType(type)

            assertTrue(sut.isScheduleCorrect(), "Should be correct for $type")
        }
    }

    @Test
    fun `IsScheduleCorrect - should be false for recurrence with period with null period`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        listOf(
            ScheduleType.EveryNDays,
            ScheduleType.EveryNWeeks,
            ScheduleType.EveryNMonths
        ).forEach { type ->
            sut.setScheduleType(type)

            assertFalse(sut.isScheduleCorrect())
        }
    }

    @Test
    fun `IsScheduleCorrect - should be false for recurrence with period with zero period`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        listOf(
            ScheduleType.EveryNDays,
            ScheduleType.EveryNWeeks,
            ScheduleType.EveryNMonths
        ).forEach { type ->
            sut.setScheduleType(type)
            sut.setRepeatPeriod(0)

            assertFalse(sut.isScheduleCorrect())
        }
    }

    @Test
    fun `IsScheduleCorrect - should be true for recurrence with period with non-zero period`() {
        sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        listOf(
            ScheduleType.EveryNDays,
            ScheduleType.EveryNWeeks,
            ScheduleType.EveryNMonths
        ).forEach { type ->
            sut.setScheduleType(type)
            sut.setRepeatPeriod(Random.nextInt(1, Int.MAX_VALUE))

            assertTrue(sut.isScheduleCorrect())
        }
    }

    @Test
    fun `Editing - should have recurring type from editing schedule`() = runTest {
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
            type = ScheduleType.EveryWeek
        )

        sut.setId(Uuid.new())

        assertEquals(ScheduleType.EveryWeek, sut.scheduleType.first())
    }

    @Test
    fun `ScheduleDuplication - should have Once recurring type when duplicating`() = runTest {
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
            type = ScheduleType.EveryWeek
        )
        savedStateHandle["duplicate"] = true

        sut.setId(Uuid.new())

        assertEquals(ScheduleType.Once, sut.scheduleType.first())
    }

    @Test
    fun `ScheduleDuplication - should add a new scheduled transaction while duplication`() =
        runTest {
            everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction()
            everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction()
            savedStateHandle["duplicate"] = true

            sut.setId(Uuid.new())
            sut.save()

            verifySuspend(VerifyMode.exactly(1)) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
            verifySuspend(VerifyMode.not) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
        }

    @Test
    fun `SavingSchedule - should add to db when creating new scheduled transaction`() = runTest {
        val id = Uuid.new()
        everySuspend { scheduledTransactionDaoMock.get(id) } returns ScheduledTransaction(id = id)
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
            id = id
        )
        everySuspend { historyScheduledTransactionDaoMock.add(any<HistoryScheduledTransaction>()) } returns Unit

        everySuspend { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) } calls { (x: ScheduledTransaction) ->
            x.id = id
        }

        sut.setId(emptyGuid())
        sut.save()

        verifySuspend(VerifyMode.exactly(1)) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
        verifySuspend(VerifyMode.not) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
    }

    @Test
    fun `SavingSchedule - should update to db when creating new scheduled transaction`() = runTest {
        val id = Uuid.new()
        everySuspend { scheduledTransactionDaoMock.get(id) } returns ScheduledTransaction(id = id)
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
            id = id
        )
        everySuspend { historyScheduledTransactionDaoMock.add(any<HistoryScheduledTransaction>()) } returns Unit

        sut.setId(id)
        sut.save()

        verifySuspend(VerifyMode.not) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
        verifySuspend(VerifyMode.exactly(1)) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
    }

    private suspend fun openSchedule(schedule: ScheduledTransaction): () -> ScheduledTransaction? {
        var saved: ScheduledTransaction? = null
        // a copy per read, like the real DAO: save() changes the instance it gets
        everySuspend { scheduledTransactionDaoMock.get(schedule.id) } calls { _ -> (saved ?: schedule).copy() }
        everySuspend { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) } calls { (x: ScheduledTransaction) ->
            saved = x
        }
        sut.setId(schedule.id)
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { sut.scheduleType.first { it == schedule.type } } }
        return { saved }
    }

    private fun postponedMonthly() = ScheduledTransaction(
        id = Uuid.new(),
        type = ScheduleType.EveryMonth,
        date = LocalDateTime(2026, 10, 5, 10, 0),
        nextPayDate = LocalDateTime(2026, 10, 7, 10, 0)
    )

    private fun executedDaily() = ScheduledTransaction(
        id = Uuid.new(),
        type = ScheduleType.EveryDay,
        date = LocalDateTime(2026, 10, 5, 10, 0),
        nextPayDate = LocalDateTime(2026, 10, 15, 10, 0),
        payedCount = 10
    )

    @Test
    fun `NextDate - should keep the postponed date when only the memo is edited`() = runTest {
        val saved = openSchedule(postponedMonthly())

        savedStateHandle["memo"] = "new memo"
        sut.save()

        assertEquals("new memo", saved()?.memo)
        assertEquals(LocalDateTime(2026, 10, 7, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should keep the date reached by executions when nothing is edited`() = runTest {
        val saved = openSchedule(executedDaily())

        sut.save()

        assertEquals(LocalDateTime(2026, 10, 15, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should keep both the date and the paid count of an execution made while the editor is open`() = runTest {
        val schedule = executedDaily()
        val saved = openSchedule(schedule)
        schedule.payedCount = 11
        schedule.nextPayDate = LocalDateTime(2026, 10, 16, 10, 0)

        sut.save()

        assertEquals(11, saved()?.payedCount)
        assertEquals(LocalDateTime(2026, 10, 16, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should be recalculated when the date is changed`() = runTest {
        val saved = openSchedule(postponedMonthly())

        sut.setDate(LocalDate(2026, 10, 20))
        sut.save()

        assertEquals(LocalDateTime(2026, 10, 20, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should be recalculated when the schedule type is changed`() = runTest {
        val saved = openSchedule(postponedMonthly())

        sut.setScheduleType(ScheduleType.LastDayOfEveryMonth)
        sut.save()

        assertEquals(LocalDateTime(2026, 10, 31, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should be recalculated when the repeat period is changed`() = runTest {
        val saved = openSchedule(
            executedDaily().apply {
                type = ScheduleType.EveryNDays
                repeatPeriod = 2
            }
        )

        sut.setRepeatPeriod(5)
        sut.save()

        assertEquals(LocalDateTime(2026, 10, 10, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `NextDate - should be recalculated when business days only is changed`() = runTest {
        // 3 Oct 2026 is a Saturday
        val saved = openSchedule(
            postponedMonthly().apply {
                date = LocalDateTime(2026, 10, 3, 10, 0)
                nextPayDate = LocalDateTime(2026, 10, 3, 10, 0)
            }
        )

        sut.setBusinessDaysOnly(true)
        sut.save()

        assertEquals(LocalDateTime(2026, 10, 5, 10, 0), saved()?.nextPayDate)
    }

    @Test
    fun `AccountIdInSchedule - sourceAccount should be UNKNOWN when setting invalid account`() =
        runTest {
            sut.setAccountId(Uuid.new())

            assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

    @Test
    fun `AccountIdInSchedule - sourceAccount should be UNKNOWN when setting transaction with invalid account`() =
        runTest {
            everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
                accountId = Uuid.new()
            )

            sut.setId(Uuid.new())

            assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

    @Test
    fun `AccountIdInSchedule - should mark changed when setting transaction with invalid account`() =
        runTest {
            allAccountsFlow.emit(emptyList())
            everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
                accountId = Uuid.new()
            )

            sut.setId(Uuid.new())
            // the account check runs on Dispatchers.IO; wait for it rather than a fixed delay
            withContext(Dispatchers.Default) { withTimeout(5.seconds) { _sut.hasChanges.first { it } } }

            assertTrue(_sut.hasChanges.value)
        }

    @Test
    fun `AccountIdInSchedule - should not mark changed when setting transaction with valid account`() =
        runTest {
            val account =
                Account(id = Uuid.new(), name = "Test account", balance = BigDecimal.ONE)
            allAccountsFlow.emit(listOf(account))
            // a VM built before this emit can combine the loaded id with the setup's stale account list and mark changed
            _sut.viewModelScope.cancel()
            _sut = createSut()
            everySuspend { scheduledTransactionDaoMock.get(any()) } returns ScheduledTransaction(
                accountId = account.id
            )

            sut.setId(Uuid.new())
            // load runs on Dispatchers.IO; let it settle before reading hasChanges
            withContext(Dispatchers.Default) { delay(100.milliseconds) }

            assertFalse(_sut.hasChanges.first())
        }

    @Test
    fun `should use lastUsedAccountIdFlow for default account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        lastUsedAccountFlow.emit(id2)
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns null
        sut.setId(Uuid.new())
        withContext(Dispatchers.Default) { delay(100.milliseconds) }

        assertEquals(id2, _sut.account.first().id)
    }

    @Test
    fun `should use first account when account is empty`() = runTest {
        val id1 = Uuid.new()
        everySuspend { accountDaoMock.firstOpenId() } returns id1
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns null
        val id2 = Uuid.new()
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        lastUsedAccountFlow.emit(emptyGuid())
        sut.setId(Uuid.new())
//        kotlinx.coroutines.delay(1000)

        withContext(Dispatchers.Default) {
            delay(500.milliseconds)
        }
        assertEquals(id1, _sut.account.first().id)
    }

    @Test
    fun `should use unknown account when using not existing account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns null
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        savedStateHandle["account"] = Uuid.new().asString()
        sut.setId(Uuid.new())
//        kotlinx.coroutines.delay(1000)

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should use unknown account when no accounts`() = runTest {
        allAccountsFlow.emit(emptyList())
        everySuspend { scheduledTransactionDaoMock.get(any()) } returns null
        savedStateHandle["account"] = Uuid.new().asString()
        sut.setId(Uuid.new())
//        kotlinx.coroutines.delay(1000)

        assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should set other-account for transfer`() = runTest {
        val id = Uuid.new()
        val otherId = Uuid.new()
        val otherAccountId = Uuid.new()
        everySuspend { scheduledTransactionDaoMock.get(id) } returns ScheduledTransaction(
            id = id,
            amount = BigDecimal.fromInt(1),
            otherTransactionId = otherId
        )
        everySuspend { scheduledTransactionDaoMock.getOther(id) } returns ScheduledTransaction(
            id = otherId,
            accountId = otherAccountId,
            amount = BigDecimal.fromInt(42),
            otherTransactionId = id
        )
        val account = Account(id = emptyGuid(), name = "Test account", balance = BigDecimal.ONE)
        allAccountsFlow.emit(listOf(account))

        sut.setId(id)
        withContext(Dispatchers.Default) { delay(500.milliseconds) }

        assertEquals(otherAccountId.asString(), savedStateHandle["other-account"])
    }

    @Test
    fun `scheduleRegularTransaction - should request transaction details`() = runTest {
        val id = Uuid.new()

        sut.scheduleRegularTransaction(id)

        verifySuspend(VerifyMode.exactly(1)) { transactionDaoMock.get(id) }
    }

    @Test
    fun `scheduleRegularTransaction - should not request tags when no transaction`() = runTest {
        val id = Uuid.new()

        sut.scheduleRegularTransaction(id)

        verifySuspend(VerifyMode.not) { tagDaoMock.getTags(id) }
        assertTrue(sut.tags.first().isEmpty())
    }

    @Test
    fun `scheduleRegularTransaction - should not request tags when transaction identifier is empty`() =
        runTest {
            val id = Uuid.new()
            everySuspend { tagDaoMock.getTags(id) } returns listOf("1", "4")
            everySuspend { transactionDaoMock.get(id) } returns Transaction(id = emptyGuid())

            sut.scheduleRegularTransaction(id)

            verifySuspend(VerifyMode.not) { tagDaoMock.getTags(id) }
            assertTrue(sut.tags.first().isEmpty())
        }

    @Test
    fun `scheduleRegularTransaction - should have transaction tags`() = runTest {
        val id = Uuid.new()
        everySuspend { tagDaoMock.getTags(id) } returns listOf("1", "4")
        everySuspend { transactionDaoMock.get(id) } returns Transaction(id = id)
        everySuspend { transactionDaoMock.getSplits(id) } returns emptyList()

        sut.scheduleRegularTransaction(id)

        verifySuspend(VerifyMode.exactly(1)) { tagDaoMock.getTags(id) }
        assertEquals("1|4", savedStateHandle["tags"])
    }
}
