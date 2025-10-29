package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.UIText
import kotlin.test.BeforeTest
import kotlin.test.Test

class ReportsViewModelUnitTest {
    private lateinit var enumeratorMock: ReportEnumerator
    private lateinit var storageProviderMock: CustomReportStorageProvider

    private lateinit var sut: ReportsViewModel

    @BeforeTest
    fun setup() {
        enumeratorMock = mock {
            every { customReports } returns flowOf(emptyList())
        }
        storageProviderMock = mock()

        sut = ReportsViewModel(enumeratorMock, storageProviderMock)
    }

    @Test
    fun `addCustomReport should call enumerator addCustomReport`() = runTest {
        val presenter =
            ReportPresenter(ReportClassType.ProfitAndLoss, UIText.Text("Foo"), UIText.Text("Bar"))
        everySuspend { enumeratorMock.addCustomReport(any()) } returns Unit

        sut.addCustomReport(presenter)

        verifySuspend { enumeratorMock.addCustomReport(presenter) }
    }

    @Test
    fun `deleteCustomReport should call enumerator deleteCustomReport`() = runTest {
        val presenter =
            ReportPresenter(ReportClassType.ProfitAndLoss, UIText.Text("Foo"), UIText.Text("Bar"))
        everySuspend { enumeratorMock.deleteCustomReport(any()) } returns Unit

        sut.deleteCustomReport(presenter)

        verifySuspend { enumeratorMock.deleteCustomReport(presenter) }
    }

    @Test
    fun `setReportsOrder should get order storage`() = runTest {
        val storeMock = mock<DataStore<Preferences>>()
        everySuspend { storageProviderMock.get(any()) } returns storeMock

        sut.setReportsOrder(emptyList())

        verifySuspend { storageProviderMock.get("reports_order") }
    }
}
