package ru.alexeystarchikov.moneywallet.helpers

import java.text.SimpleDateFormat
import java.util.*
import kotlin.test.*

class DateTimeHelperUnitTest {
    @Test
    fun resetTime_AM() {
        Calendar.getInstance().apply {
            this[2018, 9, 10, 10, 11] = 54
            resetTime()
            assertEquals(
                "2018-10-10T00:00:00.000",
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(time)
            )
        }
    }

    @Test
    fun resetTime_PM() {
        Calendar.getInstance().apply {
            this[2018, 9, 10, 17, 11] = 54
            resetTime()
            assertEquals(
                "2018-10-10T00:00:00.000",
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(time)
            )
        }
    }
}
