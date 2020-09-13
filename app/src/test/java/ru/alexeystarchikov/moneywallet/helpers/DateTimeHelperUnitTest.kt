package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.getYear
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.resetTime
import java.text.SimpleDateFormat
import java.util.*

class DateTimeHelperUnitTest {
    @Test
    fun get_year_date2017() {
        val calendar = Calendar.getInstance()
        calendar[2017, 1] = 1
        Assert.assertEquals(2017, getYear(calendar.time).toLong())
    }

    @Test
    fun get_year_date2016() {
        val calendar = Calendar.getInstance()
        calendar[2016, 3] = 20
        Assert.assertEquals(2016, getYear(calendar.time).toLong())
    }

    @Test
    fun resetTime_AM() {
        val calendar = Calendar.getInstance()
        calendar[2018, 9, 10, 10, 11] = 54
        resetTime(calendar)
        Assert.assertEquals("2018-10-10T00:00:00.000", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.time))
    }

    @Test
    fun resetTime_PM() {
        val calendar = Calendar.getInstance()
        calendar[2018, 9, 10, 17, 11] = 54
        resetTime(calendar)
        Assert.assertEquals("2018-10-10T00:00:00.000", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.time))
    }
}