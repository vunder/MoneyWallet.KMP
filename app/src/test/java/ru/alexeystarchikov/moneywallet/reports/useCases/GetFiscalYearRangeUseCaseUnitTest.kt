package ru.alexeystarchikov.moneywallet.reports.useCases

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import java.text.SimpleDateFormat
import java.util.Locale

class GetFiscalYearRangeUseCaseUnitTest {
    private lateinit var _sut: GetFiscalYearRangeUseCase
    private lateinit var _now: LocalDate
    private val _dates = arrayOf(currentLocalDateTime(), currentLocalDateTime())
    private val _formatter = SimpleDateFormat("dd.MM.yyyy HH:mm:ss.SSS")
    private val _formatter1 = LocalDateTime.Format {
        dayOfMonth()
        char('.')
        monthNumber()
        char('.')
        year()
    }

    @BeforeEach
    fun setUp() {
        _sut = GetFiscalYearRangeUseCase()
        // October 2023
        _now = LocalDate(2023, 11, 1)
    }

    @ParameterizedTest
    @MethodSource("data")
    fun `should calculate fiscal year range`(country: String, range: String) {
        val locale = Locale.getAvailableLocales().firstOrNull { it.country == country }
        if (locale == null)
            println("No locale for country $country")
        _sut(_now, _dates, locale ?: Locale.getDefault())

        Assertions.assertEquals(
            range,
            "${_formatter1.format(_dates[0])} - ${_formatter1.format(_dates[1])}",
            "Fiscal year for country $country"
        )
    }

    companion object {
        @JvmStatic
        fun data(): List<Array<Any>> =
            listOf(
                arrayOf("AU", "01.07.2023 - 01.07.2024"),
                arrayOf("AT", "01.01.2023 - 01.01.2024"),
                arrayOf("BD", "01.07.2023 - 01.07.2024"),
                arrayOf("BE", "01.01.2023 - 01.01.2024"),
                arrayOf("BR", "01.01.2023 - 01.01.2024"),
                arrayOf("CA", "01.04.2023 - 01.04.2024"),
                arrayOf("CN", "01.01.2023 - 01.01.2024"),
                arrayOf("CR", "01.10.2023 - 01.10.2024"),
                arrayOf("HR", "01.01.2023 - 01.01.2024"),
                arrayOf("EG", "01.07.2023 - 01.07.2024"),
                arrayOf("ET", "08.07.2023 - 08.07.2024"),
                arrayOf("FR", "01.01.2023 - 01.01.2024"),
                arrayOf("DE", "01.01.2023 - 01.01.2024"),
                arrayOf("GR", "01.01.2023 - 01.01.2024"),
                arrayOf("HK", "01.04.2023 - 01.04.2024"),
                arrayOf("IN", "01.04.2023 - 01.04.2024"),
                arrayOf("ID", "01.01.2023 - 01.01.2024"),
                arrayOf("IQ", "21.03.2023 - 21.03.2024"),
                arrayOf("IL", "01.01.2023 - 01.01.2024"),
                arrayOf("IT", "01.01.2023 - 01.01.2024"),
                arrayOf("JP", "01.04.2023 - 01.04.2024"),
                arrayOf("KE", "01.07.2023 - 01.07.2024"),
                arrayOf("MX", "01.01.2023 - 01.01.2024"),
                arrayOf("MD", "01.01.2023 - 01.01.2024"),
                arrayOf("NP", "16.07.2023 - 16.07.2024"),
                arrayOf("NL", "01.01.2023 - 01.01.2024"),
                arrayOf("NZ", "01.07.2023 - 01.07.2024"),
                arrayOf("NO", "01.01.2023 - 01.01.2024"),
                arrayOf("PK", "01.07.2023 - 01.07.2024"),
                arrayOf("PT", "01.01.2023 - 01.01.2024"),
                arrayOf("QA", "01.01.2023 - 01.01.2024"),
                arrayOf("IE", "01.01.2023 - 01.01.2024"),
                arrayOf("RO", "01.01.2023 - 01.01.2024"),
                arrayOf("RU", "01.01.2023 - 01.01.2024"),
                arrayOf("SG", "01.04.2023 - 01.04.2024"),
                arrayOf("ZA", "01.04.2023 - 01.04.2024"),
                arrayOf("KR", "01.01.2023 - 01.01.2024"),
                arrayOf("ES", "01.01.2023 - 01.01.2024"),
                arrayOf("SE", "01.01.2023 - 01.01.2024"),
                arrayOf("CH", "01.01.2023 - 01.01.2024"),
                arrayOf("TW", "01.01.2023 - 01.01.2024"),
                arrayOf("TH", "01.10.2023 - 01.10.2024"),
                arrayOf("TR", "01.01.2023 - 01.01.2024"),
                arrayOf("AE", "01.01.2023 - 01.01.2024"),
                arrayOf("GB", "01.04.2023 - 01.04.2024"),
                arrayOf("US", "01.10.2023 - 01.10.2024")
            )
    }
}
