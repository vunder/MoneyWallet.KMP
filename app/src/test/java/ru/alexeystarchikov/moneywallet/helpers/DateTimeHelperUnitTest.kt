package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import java.text.SimpleDateFormat
import java.util.*

class DateTimeHelperUnitTest {
    @Test
    fun get_year_date2017() {
        Calendar.getInstance().apply {
            this[2017, 1] = 1
            Assertions.assertEquals(2017, time.getDateYear())
        }
    }

    @Test
    fun get_year_date2016() {
        Calendar.getInstance().apply {
            this[2016, 3] = 20
            Assertions.assertEquals(2016, time.getDateYear())
        }
    }

    @Test
    fun resetTime_AM() {
        Calendar.getInstance().apply {
            this[2018, 9, 10, 10, 11] = 54
            resetTime()
            Assertions.assertEquals("2018-10-10T00:00:00.000", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(time))
        }
    }

    @Test
    fun resetTime_PM() {
        Calendar.getInstance().apply {
            this[2018, 9, 10, 17, 11] = 54
            resetTime()
            Assertions.assertEquals("2018-10-10T00:00:00.000", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(time))
        }
    }
}
