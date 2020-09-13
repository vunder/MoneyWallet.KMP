package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.parseReceipt
import java.util.*

class ScannerHelperUnitTest {
    @Test
    fun parseReceipt() {
        val text = "t=20190111T1851&s=851.12&fn=8710000101907145&i=9126&fp=2018193860&n=1"
        val (_, fn, fd, fpd, type, date, amount) = parseReceipt(text)
        Assert.assertEquals("Wrong fn", "8710000101907145", fn)
        Assert.assertEquals("Wrong fd", "9126", fd)
        Assert.assertEquals("Wrong fpd", "2018193860", fpd)
        Assert.assertEquals("Wrong type", 1, type.toLong())
        val calendar = Calendar.getInstance(Locale("ru", "ru"))
        calendar[2019, 0] = 11
        calendar[Calendar.AM_PM] = Calendar.AM
        calendar[Calendar.HOUR_OF_DAY] = 18
        calendar[Calendar.MINUTE] = 51
        calendar[Calendar.SECOND] = 0
        calendar[Calendar.MILLISECOND] = 0
        Assert.assertEquals("Wrong date", calendar.time, date)
        Assert.assertEquals("Wrong amount", 851.12, amount, 1e-4)
    }

    @Test
    fun parseReceipt_with00() {
        val text = "t=20190119T145900&s=450.00&fn=9284000100027396&i=65647&fp=3012867971&n=1"
        val (_, fn, fd, fpd, type, date, amount) = parseReceipt(text)
        Assert.assertEquals("Wrong fn", "9284000100027396", fn)
        Assert.assertEquals("Wrong fd", "65647", fd)
        Assert.assertEquals("Wrong fpd", "3012867971", fpd)
        Assert.assertEquals("Wrong type", 1, type.toLong())
        val calendar = Calendar.getInstance(Locale("ru", "ru"))
        calendar[2019, 0] = 19
        calendar[Calendar.AM_PM] = Calendar.AM
        calendar[Calendar.HOUR_OF_DAY] = 14
        calendar[Calendar.MINUTE] = 59
        calendar[Calendar.SECOND] = 0
        calendar[Calendar.MILLISECOND] = 0
        Assert.assertEquals("Wrong date", calendar.time, date)
        Assert.assertEquals("Wrong amount", 450.0, amount, 1e-4)
    }
}