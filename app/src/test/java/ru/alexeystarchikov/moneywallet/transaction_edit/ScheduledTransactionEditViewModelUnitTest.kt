package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import com.benasher44.uuid.Uuid
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import java.math.BigDecimal
import java.util.UUID
import kotlin.random.Random

class ScheduledTransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>

    private val sut: ScheduledTransactionEditViewModel get() = _sut as ScheduledTransactionEditViewModel

    @BeforeEach
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns locationsFlow
        }

        every { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        every { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        every { tagDaoMock.allTags } returns emptyList()
        every { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()

        _sut = ScheduledTransactionEditViewModel(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock,
            splitDataModelFactoryMock,
            mockk<SystemContactsProvider>(),
            mockk<ReceiptInfoServiceFactory>(),
            mockk<MemoProcessor>()
        )
    }

    @Nested
    inner class RepeatCount {
        @Test
        fun `setRepeatCount should set repeatCount with null when value is zero`() {
            sut.setRepeatCount(0)

            Assertions.assertNull(savedStateHandle.get<Int?>("schedule-repeat-count"))
        }

        @Test
        fun `setRepeatCount should set repeatCount with value`() {
            val value = Random.nextInt(0, Int.MAX_VALUE)
            sut.setRepeatCount(value)

            Assertions.assertEquals(value, savedStateHandle.get<Int?>("schedule-repeat-count"))
        }
    }

    @Nested
    inner class RepeatPeriod {
        @Test
        fun `setRepeatPeriod should set repeatPeriod with null when value is zero`() {
            sut.setRepeatPeriod(0)

            Assertions.assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @Test
        fun `setRepeatPeriod should set repeatPeriod with value`() {
            val value = Random.nextInt(0, Int.MAX_VALUE)
            sut.setRepeatPeriod(value)

            Assertions.assertEquals(value, savedStateHandle.get<Int?>("schedule-repeat-period"))
        }
    }

    @Nested
    inner class DaysOfWeek {
        @BeforeEach
        fun setup() {
            sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        }

        @Test
        fun `setDaysOfWeek should set repeatPeriod with null when value is empty`() {
            sut.setDaysOfWeek(emptyList())

            Assertions.assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @Test
        fun `setDaysOfWeek should set repeatPeriod`() {
            sut.setDaysOfWeek(listOf(1, 4, 5))

            Assertions.assertEquals(50, savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @Test
        fun `daysOfWeek should read from repeatPeriod`() = runTest {
            savedStateHandle["schedule-repeat-period"] = 1 + 2 + 64//0,1,6

            Assertions.assertArrayEquals(
                arrayOf(0, 1, 6).toIntArray(),
                sut.daysOfWeek.first().toIntArray()
            )
        }
    }

    @Nested
    inner class DayOfWeek {
        @BeforeEach
        fun setup() {
            sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        }

        @Test
        fun `setDayOfWeek should set repeatPeriod to null with zero value`() {
            sut.setDayOfWeek(0)

            Assertions.assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @ParameterizedTest
        @ValueSource(ints = [1, 2, 3, 4, 5, 6])
        fun `setDayOfWeek should set repeatPeriod`(v: Int) {
            sut.setDayOfWeek(v)

            Assertions.assertEquals(v, savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @ParameterizedTest
        @ValueSource(ints = [1, 2, 3, 4, 5, 6])
        fun `dayOfWeek should read from repeatPeriod`(v: Int) = runTest {
            savedStateHandle["schedule-repeat-period"] = v

            Assertions.assertEquals(v, sut.dayOfWeek.first())
        }
    }

    @Nested
    inner class WeekOfMonth {
        @BeforeEach
        fun setup() {
            sut.setScheduleType(ScheduleType.EverySomeDayOfWeekOfMonth)
        }

        @Test
        fun `setWeekOfMonth should set repeatPeriod to null with zero value`() {
            sut.setWeekOfMonth(0)

            Assertions.assertNull(savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @ParameterizedTest
        @ValueSource(ints = [1, 2, 3, 4, 5, 6])
        fun `setWeekOfMonth should set repeatPeriod`(v: Int) {
            sut.setWeekOfMonth(v)

            Assertions.assertEquals(v shl 8, savedStateHandle.get<Int?>("schedule-repeat-period"))
        }

        @ParameterizedTest
        @ValueSource(ints = [1, 2, 3, 4, 5, 6])
        fun `weekOfMonth should read from repeatPeriod`(v: Int) = runTest {
            savedStateHandle["schedule-repeat-period"] = v shl 8

            val e = sut.weekOfMonth.first()
            Assertions.assertEquals(v, e)
        }
    }

    @Nested
    inner class IsScheduleCorrect {
        @BeforeEach
        fun setup() {
            sut.setScheduleType(ScheduleType.EveryDaysOfWeek)
        }

        @Test
        fun `should be false with EveryDaysOfWeek without any day of week`() {
            Assertions.assertFalse(sut.isScheduleCorrect())
        }

        @Test
        fun `should be false with EveryDaysOfWeek and empty day of week selection`() {
            sut.setDaysOfWeek(emptyList())

            Assertions.assertFalse(sut.isScheduleCorrect())
        }

        @ParameterizedTest
        @ValueSource(ints = [0, 1, 2, 3, 4, 5, 6])
        fun `should be correct for EveryDaysOfWeek with any day of week`(dayOfWeek: Int) {
            sut.setDaysOfWeek(listOf(dayOfWeek))

            Assertions.assertTrue(sut.isScheduleCorrect())
        }

        @ParameterizedTest
        @EnumSource(
            value = ScheduleType::class,
            names = ["Once", "EveryDay", "EveryWeek", "EveryMonth", "LastDayOfEveryMonth", "EveryYear", "EverySomeDayOfWeekOfMonth", "EveryFirstBankingDayOfMonth", "EveryLastBankingDayOfMonth"]
        )
        fun `should be true for recurrence without period`(type: ScheduleType) {
            sut.setScheduleType(type)

            Assertions.assertTrue(sut.isScheduleCorrect())
        }

        @ParameterizedTest
        @EnumSource(
            value = ScheduleType::class,
            names = ["EveryNDays", "EveryNWeeks", "EveryNMonths"]
        )
        fun `should be false for recurrence with period with null period`(type: ScheduleType) {
            sut.setScheduleType(type)

            Assertions.assertFalse(sut.isScheduleCorrect())
        }

        @ParameterizedTest
        @EnumSource(
            value = ScheduleType::class,
            names = ["EveryNDays", "EveryNWeeks", "EveryNMonths"]
        )
        fun `should be false for recurrence with period with zero period`(type: ScheduleType) {
            sut.setScheduleType(type)
            sut.setRepeatPeriod(0)

            Assertions.assertFalse(sut.isScheduleCorrect())
        }

        @ParameterizedTest
        @EnumSource(
            value = ScheduleType::class,
            names = ["EveryNDays", "EveryNWeeks", "EveryNMonths"]
        )
        fun `should be true for recurrence with period with non-zero period`(type: ScheduleType) {
            sut.setScheduleType(type)
            sut.setRepeatPeriod(Random.nextInt(1, Int.MAX_VALUE))

            Assertions.assertTrue(sut.isScheduleCorrect())
        }
    }

    @Nested
    inner class Editing {
        @Test
        fun `should have recurring type from editing schedule`() = runTest {
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(
                type = ScheduleType.EveryWeek
            )
            sut.setId(Uuid.randomUUID())

            Assertions.assertEquals(ScheduleType.EveryWeek, sut.scheduleType.first())
        }
    }

    @Nested
    inner class ScheduleDuplication {
        @BeforeEach
        fun setup() {
            savedStateHandle["duplicate"] = true
        }

        @Test
        fun `should have Once recurring type when duplicating`() = runTest {
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(
                type = ScheduleType.EveryWeek
            )
            sut.setId(Uuid.randomUUID())

            Assertions.assertEquals(ScheduleType.Once, sut.scheduleType.first())
        }

        @Test
        fun `should add a new scheduled transaction while duplication`() {
            every { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) } returns Unit
            every { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) } returns Unit
            every { scheduledTransactionDaoMock[any<Uuid>()] } returns ScheduledTransaction()
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction()
            every { scheduledTransactionDaoMock.getOther(any<Uuid>()) } returns null
            every { historyScheduledTransactionDaoMock.add(any<HistoryScheduledTransaction>()) } returns Unit

            sut.setId(Uuid.randomUUID())
            sut.save()

            verify(exactly = 1) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
            verify(exactly = 0) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
        }
    }

    @Nested
    inner class SavingSchedule {
        private val id = Uuid.randomUUID()

        @BeforeEach
        fun setup() {
            every { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) } returns Unit
            every { scheduledTransactionDaoMock[id] } returns ScheduledTransaction(id = id)
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(id = id)
            every { scheduledTransactionDaoMock.getOther(any<Uuid>()) } returns null
            every { historyScheduledTransactionDaoMock.add(any<HistoryScheduledTransaction>()) } returns Unit
        }

        @Test
        fun `should add to db when creating new scheduled transaction`() {
            every { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) } answers {
                (firstArg() as ScheduledTransaction).id = id
            }

            sut.setId(emptyGuid())
            sut.save()

            verify(exactly = 1) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
            verify(exactly = 0) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
        }

        @Test
        fun `should update to db when creating new scheduled transaction`() {
            sut.setId(id)
            sut.save()

            verify(exactly = 0) { scheduledTransactionDaoMock.add(any<ScheduledTransaction>()) }
            verify(exactly = 1) { scheduledTransactionDaoMock.update(any<ScheduledTransaction>()) }
        }
    }

    @Nested
    inner class AccountIdInSchedule {
        @Test
        fun `sourceAccount should be UNKNOWN when setting invalid account`() = runTest {
            sut.accountId = Uuid.randomUUID()

            Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

        @Test
        fun `sourceAccount should be UNKNOWN when setting transaction with invalid account`() =
            runTest {
                coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(accountId = Uuid.randomUUID())

                sut.setId(Uuid.randomUUID())

                Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
            }

        @Test
        fun `should mark changed when setting transaction with invalid account`() = runTest {
            allAccountsFlow.emit(emptyList())
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(accountId = Uuid.randomUUID())

            sut.setId(Uuid.randomUUID())

            Assertions.assertTrue(_sut.hasChanges.first())
        }

        @Test
        fun `should not mark changed when setting transaction with valid account`() = runTest {
            val account = Account(id = Uuid.randomUUID(), name = "Test account", balance = BigDecimal.ONE)
            allAccountsFlow.emit(listOf(account))
            coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns ScheduledTransaction(accountId = account.id)

            sut.setId(Uuid.randomUUID())

            Assertions.assertFalse(_sut.hasChanges.first())
        }
    }

    @Test
    fun `should use lastUsedAccountIdFlow for default account`() = runTest {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()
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
        coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns null
        sut.setId(UUID.randomUUID())
//        kotlinx.coroutines.delay(2000)

        Assertions.assertEquals(id2, _sut.account.first().id)
    }

    @Test
    fun `should use first account when account is empty`() = runTest {
        val id1 = Uuid.randomUUID()
        every { accountDaoMock.firstOpenId() } returns id1
        coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns null
        val id2 = Uuid.randomUUID()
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
        sut.setId(UUID.randomUUID())
//        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(id1, _sut.account.first().id)
    }

    @Test
    fun `should use unknown account when using not existing account`() = runTest {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()
        coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns null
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
        savedStateHandle["account"] = Uuid.randomUUID()
        sut.setId(UUID.randomUUID())
//        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should use unknown account when no accounts`() = runTest {
        allAccountsFlow.emit(emptyList())
        coEvery { scheduledTransactionDaoMock.getItem(any<Uuid>()) } returns null
        savedStateHandle["account"] = Uuid.randomUUID()
        sut.setId(UUID.randomUUID())
//        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }
}
