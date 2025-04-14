package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ScannerHelperUnitTest {
    @Test
    fun parseReceipt() {
        val text = "t=20190111T1851&s=851.12&fn=8710000101907145&i=9126&fp=2018193860&n=1"
        val r = text.parseReceipt()
        assertEquals("8710000101907145", r.fn, "Wrong fn")
        assertEquals("9126", r.fd, "Wrong fd")
        assertEquals("2018193860", r.fpd, "Wrong fpd")
        assertEquals(1, r.type.toLong(), "Wrong type")
        val calendar = LocalDateTime(2019, 1, 11, 18, 51)
        assertEquals(calendar, r.date, "Wrong date")
        assertEquals(851.12, r.amount, 1e-4, "Wrong amount")
    }

    @Test
    fun parseReceipt_with00() {
        val text = "t=20190119T145900&s=450.00&fn=9284000100027396&i=65647&fp=3012867971&n=1"
        val r = text.parseReceipt()
        assertEquals("9284000100027396", r.fn, "Wrong fn")
        assertEquals("65647", r.fd, "Wrong fd")
        assertEquals("3012867971", r.fpd, "Wrong fpd")
        assertEquals(1, r.type.toLong(), "Wrong type")
        val calendar = LocalDateTime(2019, 1, 19, 14, 59)
        assertEquals(calendar, r.date, "Wrong date")
        assertEquals(450.0, r.amount, 1e-4, "Wrong amount")
    }
}
