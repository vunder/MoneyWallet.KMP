package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.junit.jupiter.api.*
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import java.util.*

class ReportDateRangeUnitTest {
    private val sdf = LocalDateTime.Format {
        dayOfMonth()
        char('/')
        monthNumber()
        char('/')
        year()
    }
    private var calendar: LocalDateTime? = null

    @Test
    @Throws(Exception::class)
    fun month1() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months1.getDates(calendar!!, dates)
        assertDates("01/08/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun prevMonth() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.PrevMonth.getDates(calendar!!, dates)
        assertDates("01/07/2018", "31/07/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun months3() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Months3.getDates(calendar!!, dates)
        assertDates("01/06/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun halfYear() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.HalfYear.getDates(calendar!!, dates)
        assertDates("01/03/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun year() {
        calendar = LocalDateTime(2018, 8, 23, 0, 0)
        val dates = Array(2) { currentLocalDateTime() }
        ReportDateRange.Year.getDates(calendar!!, dates)
        assertDates("01/09/2017", "31/08/2018", dates)
    }

    private fun assertDates(
        expectedStart: String,
        expectedEnd: String,
        dates: Array<LocalDateTime>
    ) {
        Assertions.assertEquals(expectedStart, sdf.format(dates[0]), "Wrong start date")
        Assertions.assertEquals(expectedEnd, sdf.format(dates[1]), "Wrong end date")
    }
}
