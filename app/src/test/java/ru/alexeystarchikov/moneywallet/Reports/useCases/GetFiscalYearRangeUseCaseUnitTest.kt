package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.text.DateFormat
import java.time.YearMonth
import java.util.Date

class GetFiscalYearRangeUseCaseUnitTest {
    private lateinit var _sut: GetFiscalYearRangeUseCase
    private lateinit var _now: YearMonth
    private val _dates = arrayOf<Date?>(null, null)
    private val _formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)

    @Before
    fun setUp() {
        _sut = GetFiscalYearRangeUseCase()
        // October 2023
        _now = YearMonth.of(2023, 10)
    }

    @Test
    fun `should test something`() {
        _sut(_now, _dates)

        Assert.assertEquals("1/1/23, 12:00:00 AM", _formatter.format(_dates[0]))
        Assert.assertEquals("12/31/23, 11:59:59 PM", _formatter.format(_dates[1]))
    }
}
