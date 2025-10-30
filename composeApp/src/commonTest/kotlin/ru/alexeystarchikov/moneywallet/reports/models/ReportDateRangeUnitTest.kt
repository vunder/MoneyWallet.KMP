package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReportDateRangeUnitTest {
    private val sdf = LocalDateTime.Format {
        day()
        char('/')
        monthNumber()
        char('/')
        year()
    }
    private var calendar: LocalDateTime? = null

    @Test
    fun month1() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months1.getDates(calendar!!, dates)
        assertDates("01/08/2018", "31/08/2018", dates)
    }

    @Test
    fun `month1 at the end of the month`() {
        calendar = LocalDateTime(2025, 8, 31, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months1.getDates(calendar!!, dates)
        assertDates("01/08/2025", "31/08/2025", dates)
    }

    @Test
    fun prevMonth() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.PrevMonth.getDates(calendar!!, dates)
        assertDates("01/07/2018", "31/07/2018", dates)
    }

    @Test
    fun `prevMonth at the end of the month`() {
        calendar = LocalDateTime(2025, 8, 31, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.PrevMonth.getDates(calendar!!, dates)
        assertDates("01/07/2025", "31/07/2025", dates)
    }

    @Test
    fun months3() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months3.getDates(calendar!!, dates)
        assertDates("01/06/2018", "31/08/2018", dates)
    }

    @Test
    fun `months3 at the end of the month`() {
        calendar = LocalDateTime(2025, 8, 31, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months3.getDates(calendar!!, dates)
        assertDates("01/06/2025", "31/08/2025", dates)
    }

    @Test
    fun halfYear() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.HalfYear.getDates(calendar!!, dates)
        assertDates("01/03/2018", "31/08/2018", dates)
    }

    @Test
    fun `halfYear at the end of the month`() {
        calendar = LocalDateTime(2025, 8, 31, 1, 2)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.HalfYear.getDates(calendar!!, dates)
        assertDates("01/03/2025", "31/08/2025", dates)
    }

    @Test
    fun year() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Year.getDates(calendar!!, dates)
        assertDates("01/09/2017", "31/08/2018", dates)
    }

    @Test
    fun `year at the end of the month`() {
        calendar = LocalDateTime(2025, 8, 31, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Year.getDates(calendar!!, dates)
        assertDates("01/09/2024", "31/08/2025", dates)
    }

    private fun assertDates(
        expectedStart: String,
        expectedEnd: String,
        dates: Array<LocalDateTime>
    ) {
        assertEquals(expectedStart, sdf.format(dates[0]), "Wrong start date")
        assertEquals(expectedEnd, sdf.format(dates[1]), "Wrong end date")
    }
}
