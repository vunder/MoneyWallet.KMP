package ru.alexeystarchikov.moneywallet.application

import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import kotlin.test.*

open class ScheduleOverdueCalculatorImplUnitTestBase {
    protected lateinit var _sut: ScheduleOverdueCalculatorImpl

    @BeforeTest
    fun setup() {
        _sut = ScheduleOverdueCalculatorImpl()

    }
}

class ScheduleOverdueCalculatorImplUnitTest_TodayIsOneDayBeforeDaylightSaving :
    ScheduleOverdueCalculatorImplUnitTestBase() {
    private val today = LocalDate(2024, 3, 31)

    @Test
    fun `should be TheDayBeforeYesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 29))

        assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
    }

    @Test
    fun `should be Yesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 30))

        assertEquals(ScheduleOverdue.Yesterday, result)
    }

    @Test
    fun `should be Today`() {
        val result = _sut(today, LocalDate(2024, 3, 31))

        assertEquals(ScheduleOverdue.Today, result)
    }

    @Test
    fun `should be Tomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 1))

        assertEquals(ScheduleOverdue.Tomorrow, result)
    }

    @Test
    fun `should be TheDayAfterTomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 2))

        assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
    }
}

class ScheduleOverdueCalculatorImplUnitTest_TodayIsTwoDaysBeforeDaylightSaving :
    ScheduleOverdueCalculatorImplUnitTestBase() {
    private val today = LocalDate(2024, 3, 30)

    @Test
    fun `should be TheDayBeforeYesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 28))

        assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
    }

    @Test
    fun `should be Yesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 29))

        assertEquals(ScheduleOverdue.Yesterday, result)
    }

    @Test
    fun `should be Today`() {
        val result = _sut(today, LocalDate(2024, 3, 30))

        assertEquals(ScheduleOverdue.Today, result)
    }

    @Test
    fun `should be Tomorrow`() {
        val result = _sut(today, LocalDate(2024, 3, 31))

        assertEquals(ScheduleOverdue.Tomorrow, result)
    }

    @Test
    fun `should be TheDayAfterTomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 1))

        assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
    }
}

class ScheduleOverdueCalculatorImplUnitTest_TodayIsOneDayAfterDaylightSaving :
    ScheduleOverdueCalculatorImplUnitTestBase() {
    private val today = LocalDate(2024, 4, 1)

    @Test
    fun `should be TheDayBeforeYesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 30))

        assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
    }

    @Test
    fun `should be Yesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 31))

        assertEquals(ScheduleOverdue.Yesterday, result)
    }

    @Test
    fun `should be Today`() {
        val result = _sut(today, LocalDate(2024, 4, 1))

        assertEquals(ScheduleOverdue.Today, result)
    }

    @Test
    fun `should be Tomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 2))

        assertEquals(ScheduleOverdue.Tomorrow, result)
    }

    @Test
    fun `should be TheDayAfterTomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 3))

        assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
    }
}

class ScheduleOverdueCalculatorImplUnitTest_TodayIsTwoDaysAfterDaylightSaving :
    ScheduleOverdueCalculatorImplUnitTestBase() {
    private val today = LocalDate(2024, 4, 2)

    @Test
    fun `should be TheDayBeforeYesterday`() {
        val result = _sut(today, LocalDate(2024, 3, 31))

        assertEquals(ScheduleOverdue.TheDayBeforeYesterday, result)
    }

    @Test
    fun `should be Yesterday`() {
        val result = _sut(today, LocalDate(2024, 4, 1))

        assertEquals(ScheduleOverdue.Yesterday, result)
    }

    @Test
    fun `should be Today`() {
        val result = _sut(today, LocalDate(2024, 4, 2))

        assertEquals(ScheduleOverdue.Today, result)
    }

    @Test
    fun `should be Tomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 3))

        assertEquals(ScheduleOverdue.Tomorrow, result)
    }

    @Test
    fun `should be TheDayAfterTomorrow`() {
        val result = _sut(today, LocalDate(2024, 4, 4))

        assertEquals(ScheduleOverdue.TheDayAfterTomorrow, result)
    }
}
