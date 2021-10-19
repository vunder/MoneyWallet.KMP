package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import java.util.*

class ScannerHelperUnitTest {
    @Test
    fun parseReceipt() {
        val text = "t=20190111T1851&s=851.12&fn=8710000101907145&i=9126&fp=2018193860&n=1"
        val r = text.parseReceipt()
        Assertions.assertEquals("8710000101907145", r.fn, "Wrong fn")
        Assertions.assertEquals("9126", r.fd, "Wrong fd")
        Assertions.assertEquals("2018193860", r.fpd, "Wrong fpd")
        Assertions.assertEquals(1, r.type.toLong(), "Wrong type")
        val calendar = Calendar.getInstance(Locale("ru", "ru"))
        calendar[2019, 0] = 11
        calendar[Calendar.AM_PM] = Calendar.AM
        calendar[Calendar.HOUR_OF_DAY] = 18
        calendar[Calendar.MINUTE] = 51
        calendar[Calendar.SECOND] = 0
        calendar[Calendar.MILLISECOND] = 0
        Assertions.assertEquals(calendar.time, r.date, "Wrong date")
        Assertions.assertEquals(851.12, r.amount, 1e-4, "Wrong amount")
    }

    @Test
    fun parseReceipt_with00() {
        val text = "t=20190119T145900&s=450.00&fn=9284000100027396&i=65647&fp=3012867971&n=1"
        val r = text.parseReceipt()
        Assertions.assertEquals("9284000100027396", r.fn, "Wrong fn")
        Assertions.assertEquals("65647", r.fd, "Wrong fd")
        Assertions.assertEquals("3012867971", r.fpd, "Wrong fpd")
        Assertions.assertEquals(1, r.type.toLong(), "Wrong type")
        val calendar = Calendar.getInstance(Locale("ru", "ru"))
        calendar[2019, 0] = 19
        calendar[Calendar.AM_PM] = Calendar.AM
        calendar[Calendar.HOUR_OF_DAY] = 14
        calendar[Calendar.MINUTE] = 59
        calendar[Calendar.SECOND] = 0
        calendar[Calendar.MILLISECOND] = 0
        Assertions.assertEquals(calendar.time, r.date, "Wrong date")
        Assertions.assertEquals(450.0, r.amount, 1e-4, "Wrong amount")
    }
}
