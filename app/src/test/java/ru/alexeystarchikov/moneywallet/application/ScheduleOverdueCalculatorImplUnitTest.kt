package ru.alexeystarchikov.moneywallet.application

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import java.time.LocalDate

class ScheduleOverdueCalculatorImplUnitTest {
    private lateinit var _sut: ScheduleOverdueCalculatorImpl

    @BeforeEach
    fun setup() {
        _sut = ScheduleOverdueCalculatorImpl()
    }

    @Nested
    inner class TodayIsOneDayBeforeDaylightSaving {
        private val today = LocalDate.of(2024, 3, 31)

        @Test
        fun `should be TheDayBeforeYesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 29))

            Assertions.assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
        }

        @Test
        fun `should be Yesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 30))

            Assertions.assertEquals(ScheduleOverdue.Yesterday, result)
        }

        @Test
        fun `should be Today`() {
            val result = _sut(today, LocalDate.of(2024, 3, 31))

            Assertions.assertEquals(ScheduleOverdue.Today, result)
        }

        @Test
        fun `should be Tomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 1))

            Assertions.assertEquals(ScheduleOverdue.Tomorrow, result)
        }

        @Test
        fun `should be TheDayAfterTomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 2))

            Assertions.assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
        }
    }

    @Nested
    inner class TodayIsTwoDaysBeforeDaylightSaving {
        private val today = LocalDate.of(2024, 3, 30)

        @Test
        fun `should be TheDayBeforeYesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 28))

            Assertions.assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
        }

        @Test
        fun `should be Yesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 29))

            Assertions.assertEquals(ScheduleOverdue.Yesterday, result)
        }

        @Test
        fun `should be Today`() {
            val result = _sut(today, LocalDate.of(2024, 3, 30))

            Assertions.assertEquals(ScheduleOverdue.Today, result)
        }

        @Test
        fun `should be Tomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 3, 31))

            Assertions.assertEquals(ScheduleOverdue.Tomorrow, result)
        }

        @Test
        fun `should be TheDayAfterTomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 1))

            Assertions.assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
        }
    }

    @Nested
    inner class TodayIsOneDayAfterDaylightSaving {
        private val today = LocalDate.of(2024, 4, 1)

        @Test
        fun `should be TheDayBeforeYesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 30))

            Assertions.assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
        }

        @Test
        fun `should be Yesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 31))

            Assertions.assertEquals(ScheduleOverdue.Yesterday, result)
        }

        @Test
        fun `should be Today`() {
            val result = _sut(today, LocalDate.of(2024, 4, 1))

            Assertions.assertEquals(ScheduleOverdue.Today, result)
        }

        @Test
        fun `should be Tomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 2))

            Assertions.assertEquals(ScheduleOverdue.Tomorrow, result)
        }

        @Test
        fun `should be TheDayAfterTomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 3))

            Assertions.assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
        }
    }

    @Nested
    inner class TodayIsTwoDaysAfterDaylightSaving {
        private val today = LocalDate.of(2024, 4, 2)

        @Test
        fun `should be TheDayBeforeYesterday`() {
            val result = _sut(today, LocalDate.of(2024, 3, 31))

            Assertions.assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
        }

        @Test
        fun `should be Yesterday`() {
            val result = _sut(today, LocalDate.of(2024, 4, 1))

            Assertions.assertEquals(ScheduleOverdue.Yesterday, result)
        }

        @Test
        fun `should be Today`() {
            val result = _sut(today, LocalDate.of(2024, 4, 2))

            Assertions.assertEquals(ScheduleOverdue.Today, result)
        }

        @Test
        fun `should be Tomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 3))

            Assertions.assertEquals(ScheduleOverdue.Tomorrow, result)
        }

        @Test
        fun `should be TheDayAfterTomorrow`() {
            val result = _sut(today, LocalDate.of(2024, 4, 4))

            Assertions.assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
        }
    }
}