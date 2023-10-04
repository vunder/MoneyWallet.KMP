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
        val locale = Locale.getAvailableLocales().firstOrNull { it.country == country }
        if (locale == null)
            println("No locale for country $country")
        _sut(_now, _dates, locale ?: Locale.getDefault())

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
                arrayOf("AT", "01.01.2023 - 31.12.2023"),
                arrayOf("BD", "01.07.2023 - 30.06.2024"),
                arrayOf("BE", "01.01.2023 - 31.12.2023"),
                arrayOf("BR", "01.01.2023 - 31.12.2023"),
                arrayOf("CA", "01.04.2023 - 31.03.2024"),
                arrayOf("CN", "01.01.2023 - 31.12.2023"),
                arrayOf("CR", "01.10.2023 - 30.09.2024"),
                arrayOf("HR", "01.01.2023 - 31.12.2023"),
                arrayOf("EG", "01.07.2023 - 30.06.2024"),
                arrayOf("ET", "08.07.2023 - 07.07.2024"),
                arrayOf("FR", "01.01.2023 - 31.12.2023"),
                arrayOf("DE", "01.01.2023 - 31.12.2023"),
                arrayOf("GR", "01.01.2023 - 31.12.2023"),
                arrayOf("HK", "01.04.2023 - 31.03.2024"),
                arrayOf("IN", "01.04.2023 - 31.03.2024"),
                arrayOf("ID", "01.01.2023 - 31.12.2023"),
                arrayOf("IQ", "21.03.2023 - 20.03.2024"),
                arrayOf("IL", "01.01.2023 - 31.12.2023"),
                arrayOf("IT", "01.01.2023 - 31.12.2023"),
                arrayOf("JP", "01.04.2023 - 31.03.2024"),
                arrayOf("KE", "01.07.2023 - 30.06.2024"),
                arrayOf("MX", "01.01.2023 - 31.12.2023"),
                arrayOf("MD", "01.01.2023 - 31.12.2023"),
                arrayOf("NP", "16.07.2023 - 15.07.2024"),
                arrayOf("NL", "01.01.2023 - 31.12.2023"),
                arrayOf("NZ", "01.07.2023 - 30.06.2024"),
                arrayOf("NO", "01.01.2023 - 31.12.2023"),
                arrayOf("PK", "01.07.2023 - 30.06.2024"),
                arrayOf("PT", "01.01.2023 - 31.12.2023"),
                arrayOf("QA", "01.01.2023 - 31.12.2023"),
                arrayOf("IE", "01.01.2023 - 31.12.2023"),
                arrayOf("RO", "01.01.2023 - 31.12.2023"),
                arrayOf("RU", "01.01.2023 - 31.12.2023"),
                arrayOf("SG", "01.04.2023 - 31.03.2024"),
                arrayOf("ZA", "01.04.2023 - 31.03.2024"),
                arrayOf("KR", "01.01.2023 - 31.12.2023"),
                arrayOf("ES", "01.01.2023 - 31.12.2023"),
                arrayOf("SE", "01.01.2023 - 31.12.2023"),
                arrayOf("CH", "01.01.2023 - 31.12.2023"),
                arrayOf("TW", "01.01.2023 - 31.12.2023"),
                arrayOf("TH", "01.10.2023 - 30.09.2024"),
                arrayOf("TR", "01.01.2023 - 31.12.2023"),
                arrayOf("AE", "01.01.2023 - 31.12.2023"),
                arrayOf("GB", "01.04.2023 - 31.03.2024"),
                arrayOf("US", "01.10.2023 - 30.09.2024")
            )
    }
}
