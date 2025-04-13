package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.TextUI
import kotlin.test.BeforeTest
import kotlin.test.Test

class ReportDetailsViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var configLoaderMock: ReportConfigLoader
    private lateinit var reportEnumeratorMock: ReportEnumerator
    private lateinit var reportCalculatorFactoryMock: ReportCalculatorFactory
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor

    private lateinit var sut: ReportDetailsViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()
        configLoaderMock = mock()
        reportEnumeratorMock = mock()
        reportCalculatorFactoryMock = mock()
        preferenceAccessorMock = mock()

        sut = ReportDetailsViewModel(
            savedStateHandleMock,
            configLoaderMock,
            reportEnumeratorMock,
            reportCalculatorFactoryMock,
            mock(),
            preferenceAccessorMock
        )
    }

    @Test
    fun `saveNewReport should save report to configuration loader`() = runTest {
        everySuspend { configLoaderMock.save(any(), any(), any()) } returns Unit
        savedStateHandleMock["reportType"] = ReportClassType.Receivers
        savedStateHandleMock["configName"] = "123"
        val presenter = ReportPresenter(
            reportType = ReportClassType.Receivers,
            name = TextUI.StringText("foo"),
            description = TextUI.StringText("goo"),
            configName = "my-cfg"
        )

        sut.saveNewReport(presenter).join()

        verifySuspend { configLoaderMock.save(ReportClassType.Receivers, "my-cfg", any()) }
    }
}