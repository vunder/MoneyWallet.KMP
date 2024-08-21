package ru.alexeystarchikov.moneywallet.reports.useCases

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateWithoutTime
import java.text.SimpleDateFormat
import java.time.LocalDate

class LocalDateExtensionsUnitTest {
    private val _timeFormatter = SimpleDateFormat("HH:mm:ss")
    private val _dateFormatter = SimpleDateFormat("d.M.Y")

    @Test
    fun `toDateWithoutTime should return the beginning of the day`() {
        val date = LocalDate.now().toDateWithoutTime()
        Assertions.assertEquals("00:00:00", _timeFormatter.format(date))
    }

    @Test
    fun `toDateWithoutTime should not change date`() {
        val now = LocalDate.now()
        val date = now.toDateWithoutTime()
        Assertions.assertEquals("${now.dayOfMonth}.${now.monthValue}.${now.year}", _dateFormatter.format(date))
    }
}
