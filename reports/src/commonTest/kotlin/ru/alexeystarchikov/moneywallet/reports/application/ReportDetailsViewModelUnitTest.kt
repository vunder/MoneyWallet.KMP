package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.UIText
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReportDetailsViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var configLoaderMock: ReportConfigLoader
    private lateinit var reportEnumeratorMock: ReportEnumerator
    private lateinit var reportCalculatorFactoryMock: ReportCalculatorFactory
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform
    private lateinit var configMock: ReportConfiguration
    private lateinit var calculatorMock: ReportCalculator

    private lateinit var sut: ReportDetailsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        savedStateHandleMock = SavedStateHandle()
        configLoaderMock = mock()
        reportEnumeratorMock = mock()
        reportCalculatorFactoryMock = mock()
        preferenceAccessorMock = mock()
        platformMock = mock()
        configMock = mock {
            every { addOnChangeListener(any()) } returns Unit
        }
        calculatorMock = mock {
            every { defaultDateRange } returns ReportDateRange.Months3
        }

        sut = ReportDetailsViewModel(
            savedStateHandleMock,
            configLoaderMock,
            reportEnumeratorMock,
            reportCalculatorFactoryMock,
            mock(),
            preferenceAccessorMock,
            platformMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `saveNewReport should save report to configuration loader`() = runTest {
        everySuspend { configLoaderMock.save(any(), any(), any()) } returns Unit
        everySuspend { configLoaderMock.load(any(), any()) } returns mock(MockMode.autofill)
        savedStateHandleMock["reportType"] = ReportClassType.Receivers.name
        savedStateHandleMock["configName"] = "123"
        val presenter = ReportPresenter(
            reportType = ReportClassType.Receivers,
            name = UIText.Text("foo"),
            description = UIText.Text("goo"),
            configName = "my-cfg"
        )

        sut.saveNewReport(presenter).join()

        verifySuspend { configLoaderMock.save(ReportClassType.Receivers, "my-cfg", any()) }
    }

    private fun setupExpansion(
        frequency: ReportFrequency,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ) {
        every { configMock.reportFrequency(any()) } returns frequency
        every { configMock.isAllTheTime(any()) } returns false
        every { configMock.setDateRange(any(), any()) } returns Unit
        every { configMock.setDates(any()) } returns Unit
        every { configMock.getDateRange(any(), any()) } calls {
            val dates = it.arg<Array<LocalDateTime>>(0)
            dates[0] = startDate
            dates[1] = endDate
        }
        everySuspend { configLoaderMock.load(any(), any()) } returns configMock
        every { reportCalculatorFactoryMock.createCalculator(any(), any()) } returns calculatorMock
        savedStateHandleMock["reportType"] = ReportClassType.ProfitAndLoss.name
        savedStateHandleMock["configName"] = ""
    }

    @Test
    fun `expandLeftBorder calls setDateRange with Custom`() = runTest {
        val start = LocalDateTime(2024, 4, 1, 0, 0)
        val end = LocalDateTime(2024, 6, 30, 23, 59, 59)
        setupExpansion(ReportFrequency.Month, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDateRange(ReportDateRange.Custom, ReportDateRange.Months3)
        }
    }

    @Test
    fun `expandLeftBorder shifts start back 3 months for Month frequency`() = runTest {
        val start = LocalDateTime(2024, 4, 1, 0, 0)
        val end = LocalDateTime(2024, 6, 30, 23, 59, 59)
        setupExpansion(ReportFrequency.Month, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDates(matches { dates ->
                dates[0] == LocalDateTime(2024, 1, 1, 0, 0) && dates[1] == end
            })
        }
    }

    @Test
    fun `expandLeftBorder shifts start back 3 days for Day frequency`() = runTest {
        val start = LocalDateTime(2024, 3, 10, 0, 0)
        val end = LocalDateTime(2024, 3, 31, 23, 59, 59)
        setupExpansion(ReportFrequency.Day, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDates(matches { dates ->
                dates[0] == LocalDateTime(2024, 3, 7, 0, 0) && dates[1] == end
            })
        }
    }

    @Test
    fun `expandLeftBorder shifts start back 3 weeks for Week frequency`() = runTest {
        val start = LocalDateTime(2024, 3, 22, 0, 0)
        val end = LocalDateTime(2024, 3, 31, 23, 59, 59)
        setupExpansion(ReportFrequency.Week, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDates(matches { dates ->
                dates[0] == LocalDateTime(2024, 3, 1, 0, 0) && dates[1] == end
            })
        }
    }

    @Test
    fun `expandLeftBorder shifts start back 3 years for Year frequency`() = runTest {
        val start = LocalDateTime(2024, 1, 1, 0, 0)
        val end = LocalDateTime(2024, 12, 31, 23, 59, 59)
        setupExpansion(ReportFrequency.Year, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDates(matches { dates ->
                dates[0] == LocalDateTime(2021, 1, 1, 0, 0) && dates[1] == end
            })
        }
    }

    @Test
    fun `expandLeftBorder shifts start back 3 years for CustomYear frequency`() = runTest {
        val start = LocalDateTime(2024, 7, 1, 0, 0)
        val end = LocalDateTime(2025, 6, 30, 23, 59, 59)
        setupExpansion(ReportFrequency.CustomYear, start, end)

        sut.expandLeftBorder().join()

        verify(VerifyMode.exactly(1)) {
            configMock.setDates(matches { dates ->
                dates[0] == LocalDateTime(2021, 7, 1, 0, 0) && dates[1] == end
            })
        }
    }

    @Test
    fun `canExpandLeft is true when isAllTheTime returns false`() = runTest {
        val start = LocalDateTime(2024, 1, 1, 0, 0)
        val end = LocalDateTime(2024, 3, 31, 23, 59, 59)
        setupExpansion(ReportFrequency.Month, start, end)

        val collectJob = launch { sut.canExpandLeft.collect {} }
        advanceUntilIdle()

        assertTrue(sut.canExpandLeft.value)
        collectJob.cancel()
    }

    @Test
    fun `saveNewReport should set state`() = runTest {
        everySuspend { configLoaderMock.save(any(), any(), any()) } returns Unit
        everySuspend { configLoaderMock.load(any(), any()) } returns mock(MockMode.autofill)
        savedStateHandleMock["reportType"] = ReportClassType.Receivers.name
        savedStateHandleMock["configName"] = "123"
        val presenter = ReportPresenter(
            reportType = ReportClassType.Receivers,
            name = UIText.Text("foo"),
            description = UIText.Text("goo"),
            configName = "my-cfg"
        )

        sut.saveNewReport(presenter).join()

        assertEquals(ReportClassType.Receivers.name, savedStateHandleMock["reportType"])
        assertEquals("my-cfg", savedStateHandleMock["configName"])
    }

    @Test
    fun `reportTitle should be empty`() = runTest {
        assertEquals("", sut.reportTitle.first(), "reportTitle should be empty by default")
    }

    @Test
    fun `reportTitle should have value from state when no presenter`() = runTest {
        savedStateHandleMock["reportTitle"] = "My report"
        sut = ReportDetailsViewModel(
            savedStateHandleMock,
            configLoaderMock,
            reportEnumeratorMock,
            reportCalculatorFactoryMock,
            mock(),
            preferenceAccessorMock,
            platformMock
        )

        assertEquals("My report", sut.reportTitle.first())
    }

    @Test
    fun `reportTitle should have value presenter`() = runTest {
        savedStateHandleMock["reportTitle"] = "My report"
        savedStateHandleMock["reportType"] = ReportClassType.Receivers.name
        savedStateHandleMock["configName"] = "123"
        every {
            reportEnumeratorMock.getTitle(ReportClassType.Receivers, "123")
        } returns flowOf(UIText.Text("New report"))
        sut = ReportDetailsViewModel(
            savedStateHandleMock,
            configLoaderMock,
            reportEnumeratorMock,
            reportCalculatorFactoryMock,
            mock(),
            preferenceAccessorMock,
            platformMock
        )

        assertEquals("New report", sut.reportTitle.first())
    }
}
