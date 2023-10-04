package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.LocalDate

class LocalDateExtensionsUnitTest {
    private val _timeFormatter = SimpleDateFormat("HH:mm:ss")
    private val _dateFormatter = SimpleDateFormat("d.M.Y")

    @Test
    fun `toStartDate should return the beginning of the day`() {
        val date = LocalDate.now().toStartDate()
        Assert.assertEquals("00:00:00", _timeFormatter.format(date))
    }

    @Test
    fun `toStartDate should not change date`() {
        val now = LocalDate.now()
        val date = now.toStartDate()
        Assert.assertEquals("${now.dayOfMonth}.${now.monthValue}.${now.year}", _dateFormatter.format(date))
    }

    @Test
    fun `toEndDate should return the end of the day`() {
        val date = LocalDate.now().toEndDate()
        Assert.assertEquals("23:59:59", _timeFormatter.format(date))
    }

    @Test
    fun `toEndDate should not change date`() {
        val now = LocalDate.now()
        val date = now.toEndDate()
        Assert.assertEquals("${now.dayOfMonth}.${now.monthValue}.${now.year}", _dateFormatter.format(date))
    }
}
