package ru.alexeystarchikov.moneywallet.data

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import moneywallet.transactions_kit.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.template_date
import moneywallet.transactions_kit.generated.resources.template_day
import moneywallet.transactions_kit.generated.resources.template_time
import moneywallet.transactions_kit.generated.resources.template_year
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MemoProcessorImplUnitTest {
    private lateinit var resProviderMock: StringResourceProvider
    private lateinit var sut: MemoProcessorImpl

    @BeforeTest
    fun setup() {
        resProviderMock = mock(MockMode.autofill)

        sut = MemoProcessorImpl(resProviderMock)
    }

    @Test
    fun `should replace DATE`() = runTest {
        everySuspend { resProviderMock.get(Res.string.template_date) } returns "foo"

        listOf("date", "DATE", "FOO").forEach { template ->
            val result = sut.processTemplates(
                "some {$template} result",
                LocalDate(2025, 3, 18).atTime(0, 0)
            )

            assertEquals("some 2025-03-18 result", result)
        }
    }

    @Test
    fun `should replace TIME`() = runTest {
        everySuspend { resProviderMock.get(Res.string.template_time) } returns "foo"

        listOf("time", "TIME", "FOO").forEach { template ->
            val result = sut.processTemplates(
                "some {$template} result",
                LocalDate(2025, 3, 18).atTime(17, 42, 55)
            )

            assertEquals("some 17:42:55 result", result)
        }
    }

    @Test
    fun `should replace DAY`() = runTest {
        everySuspend { resProviderMock.get(Res.string.template_day) } returns "foo"

        listOf("day", "DAY", "FOO").forEach { template ->
            val result = sut.processTemplates(
                "some {$template} result",
                LocalDate(2025, 3, 18).atTime(17, 42, 55)
            )

            assertEquals("some 18 result", result)
        }
    }

    @Test
    fun `should replace DAY with positive shift`() = runTest {
        val result = sut.processTemplates(
            "some {day + 10} result",
            LocalDate(2025, 3, 18).atTime(17, 42, 55)
        )

        assertEquals("some 28 result", result)
    }

    @Test
    fun `should replace DAY with negative shift`() = runTest {
        val result = sut.processTemplates(
            "some {day-7} result",
            LocalDate(2025, 3, 18).atTime(17, 42, 55)
        )

        assertEquals("some 11 result", result)
    }

    @Test
    fun `should replace YEAR`() = runTest {
        everySuspend { resProviderMock.get(Res.string.template_year) } returns "foo"

        listOf("year", "YEAR", "FOO").forEach { template ->
            val result = sut.processTemplates(
                "some {$template} result",
                LocalDate(2025, 3, 18).atTime(17, 42, 55)
            )

            assertEquals("some 2025 result", result)
        }
    }

    @Test
    fun `should replace YEAR with positive shift`() = runTest {
        val result = sut.processTemplates(
            "some {year+2} result",
            LocalDate(2025, 3, 18).atTime(17, 42, 55)
        )

        assertEquals("some 2027 result", result)
    }

    @Test
    fun `should replace YEAR with negative shift`() = runTest {
        val result = sut.processTemplates(
            "some {year-15} result",
            LocalDate(2025, 3, 18).atTime(17, 42, 55)
        )

        assertEquals("some 2010 result", result)
    }
}
