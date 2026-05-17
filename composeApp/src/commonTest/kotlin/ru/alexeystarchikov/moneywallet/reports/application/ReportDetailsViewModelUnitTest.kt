package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.UIText
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ReportDetailsViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var configLoaderMock: ReportConfigLoader
    private lateinit var reportEnumeratorMock: ReportEnumerator
    private lateinit var reportCalculatorFactoryMock: ReportCalculatorFactory
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform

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
}
