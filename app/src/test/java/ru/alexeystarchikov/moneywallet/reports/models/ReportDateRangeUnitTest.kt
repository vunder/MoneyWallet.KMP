package ru.alexeystarchikov.moneywallet.reports.models

import org.junit.jupiter.api.*
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import java.text.SimpleDateFormat
import java.util.*

class ReportDateRangeUnitTest {
    private val sdf = SimpleDateFormat("dd/MM/yyyy")
    private var calendar: Calendar? = null

    @BeforeEach
    fun setup() {
        val locale = Locale("ru", "ru")
        calendar = Calendar.getInstance(locale)
    }

    @Test
    @Throws(Exception::class)
    fun month1() {
        calendar!![2018, 7] = 23
        val dates = Array(2) { Date() }
        ReportDateRange.Months1.getDates(calendar!!.time, dates)
        assertDates("01/08/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun prevMonth() {
        calendar!![2018, 7] = 23
        val dates = Array(2) { Date() }
        ReportDateRange.PrevMonth.getDates(calendar!!.time, dates)
        assertDates("01/07/2018", "31/07/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun months3() {
        calendar!![2018, 7] = 23
        val dates = Array(2) { Date() }
        ReportDateRange.Months3.getDates(calendar!!.time, dates)
        assertDates("01/06/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun halfYear() {
        calendar!![2018, 7] = 23
        val dates = Array(2) { Date() }
        ReportDateRange.HalfYear.getDates(calendar!!.time, dates)
        assertDates("01/03/2018", "31/08/2018", dates)
    }

    @Test
    @Throws(Exception::class)
    fun year() {
        calendar!![2018, 7] = 23
        val dates = Array(2) { Date() }
        ReportDateRange.Year.getDates(calendar!!.time, dates)
        assertDates("01/09/2017", "31/08/2018", dates)
    }

    private fun assertDates(expectedStart: String, expectedEnd: String, dates: Array<Date>) {
        Assertions.assertEquals(expectedStart, sdf.format(dates[0]), "Wrong start date")
        Assertions.assertEquals(expectedEnd, sdf.format(dates[1]), "Wrong end date")
    }
}
