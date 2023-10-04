package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.util.Date
import java.util.Locale

@RunWith(Parameterized::class)
class GetFiscalYearRangeUseCaseUnitTest(
    private val country: String,
    private val range: String
) {
    private lateinit var _sut: GetFiscalYearRangeUseCase
    private lateinit var _now: YearMonth
    private val _dates = arrayOf<Date?>(null, null)
    private val _formatter = SimpleDateFormat("dd.MM.yyyy HH:mm:ss.SSS")
    private val _formatter1 = SimpleDateFormat("dd.MM.yyyy")

    @Before
    fun setUp() {
        _sut = GetFiscalYearRangeUseCase()
        // October 2023
        _now = YearMonth.of(2023, 10)
    }

    @Test
    fun `should calculate fiscal year range`() {
        _sut(_now, _dates, Locale.getAvailableLocales().first { it.country == country })

        Assert.assertEquals(
            "Fiscal year for country $country",
            range,
            "${_formatter1.format(_dates[0])} - ${_formatter1.format(_dates[1])}"
        )
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters
        fun data(): List<Array<Any>> =
            listOf(
                arrayOf("AU", "01.07.2023 - 30.06.2024"),
                arrayOf("AT", "01.01.2023 - 31.12.2023")
            )
    }
}
