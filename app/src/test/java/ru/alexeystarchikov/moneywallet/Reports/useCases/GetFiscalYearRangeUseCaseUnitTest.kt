package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.util.Date

class GetFiscalYearRangeUseCaseUnitTest {
    private lateinit var _sut: GetFiscalYearRangeUseCase
    private lateinit var _now: YearMonth
    private val _dates = arrayOf<Date?>(null, null)
    private val _formatter = SimpleDateFormat("dd.MM.yyy HH:mm:ss.SSS")

    @Before
    fun setUp() {
        _sut = GetFiscalYearRangeUseCase()
        // October 2023
        _now = YearMonth.of(2023, 10)
    }

    @Test
    fun `should test something`() {
        _sut(_now, _dates)
        DateFormat.getDateTimeInstance()

        Assert.assertEquals("01.01.2023 00:00:00.000", _formatter.format(_dates[0]))
        Assert.assertEquals("31.12.2023 23:59:59.999", _formatter.format(_dates[1]))
    }
}
