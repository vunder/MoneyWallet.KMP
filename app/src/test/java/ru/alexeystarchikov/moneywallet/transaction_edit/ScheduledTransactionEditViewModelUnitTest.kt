package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import kotlin.random.Random

class ScheduledTransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>
    private lateinit var memoProcessorMock: MemoProcessor

    private val sut: ScheduledTransactionEditViewModel get() = _sut as ScheduledTransactionEditViewModel

    @BeforeEach
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns locationsFlow
        }

        memoProcessorMock = mockk<MemoProcessor>()

        _sut = ScheduledTransactionEditViewModel(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock,
            splitDataModelFactoryMock,
            mockk<SystemContactsProvider>(),
            memoProcessorMock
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
}