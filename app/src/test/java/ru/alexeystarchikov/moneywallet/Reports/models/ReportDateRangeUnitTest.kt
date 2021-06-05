package ru.alexeystarchikov.moneywallet.Reports.models

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.*

class ReportDateRangeUnitTest {
    private val sdf = SimpleDateFormat("dd/MM/yyyy")
    private var calendar: Calendar? = null

    @Before
    fun setup() {
        val locale = Locale("ru", "ru")
        calendar = Calendar.getInstance(locale)
    }

    @Test
    @Throws(Exception::class)
    fun month1() {
        calendar!![2018, 7] = 23
        val dates = arrayOfNulls<Date>(2)
        ReportDateRange.Months1.getDates(calendar!!.time, dates)
        Assert.assertEquals("Wrong start date", "01/08/2018", sdf.format(dates[0]))
        Assert.assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]))
    }

    @Test
    @Throws(Exception::class)
    fun prevMonth() {
        calendar!![2018, 7] = 23
        val dates = arrayOfNulls<Date>(2)
        ReportDateRange.PrevMonth.getDates(calendar!!.time, dates)
        Assert.assertEquals("Wrong start date", "01/07/2018", sdf.format(dates[0]))
        Assert.assertEquals("Wrong end date", "31/07/2018", sdf.format(dates[1]))
    }

    @Test
    @Throws(Exception::class)
    fun months3() {
        calendar!![2018, 7] = 23
        val dates = arrayOfNulls<Date>(2)
        ReportDateRange.Months3.getDates(calendar!!.time, dates)
        Assert.assertEquals("Wrong start date", "01/06/2018", sdf.format(dates[0]))
        Assert.assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]))
    }

    @Test
    @Throws(Exception::class)
    fun halfYear() {
        calendar!![2018, 7] = 23
        val dates = arrayOfNulls<Date>(2)
        ReportDateRange.HalfYear.getDates(calendar!!.time, dates)
        Assert.assertEquals("Wrong start date", "01/03/2018", sdf.format(dates[0]))
        Assert.assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]))
    }

    @Test
    @Throws(Exception::class)
    fun year() {
        calendar!![2018, 7] = 23
        val dates = arrayOfNulls<Date>(2)
        ReportDateRange.Year.getDates(calendar!!.time, dates)
        Assert.assertEquals("Wrong start date", "01/09/2017", sdf.format(dates[0]))
        Assert.assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]))
    }
}
