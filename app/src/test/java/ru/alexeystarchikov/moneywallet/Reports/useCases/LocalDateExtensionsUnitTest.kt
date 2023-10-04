package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.LocalDate

class LocalDateExtensionsUnitTest {
    private val _timeFormatter = SimpleDateFormat("HH:mm:ss")
    private val _dateFormatter = SimpleDateFormat("d.M.Y")

    @Test
    fun `toDateWithoutTime should return the beginning of the day`() {
        val date = LocalDate.now().toDateWithoutTime()
        Assert.assertEquals("00:00:00", _timeFormatter.format(date))
    }

    @Test
    fun `toDateWithoutTime should not change date`() {
        val now = LocalDate.now()
        val date = now.toDateWithoutTime()
        Assert.assertEquals("${now.dayOfMonth}.${now.monthValue}.${now.year}", _dateFormatter.format(date))
    }
}
