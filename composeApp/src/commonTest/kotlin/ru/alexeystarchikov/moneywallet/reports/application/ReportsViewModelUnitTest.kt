package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.UIText
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertSame

class ReportsViewModelUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var enumeratorMock: ReportEnumerator
    private lateinit var storageProviderMock: CustomReportStorageProvider
    private val standardReportsFlow = MutableSharedFlow<List<ReportPresenter>>(1)
    private val customReportsFlow = MutableSharedFlow<List<ReportPresenter>>(1)

    private lateinit var sut: ReportsViewModel

    @BeforeTest
    fun setup() {
        enumeratorMock = mock {
            every { customReports } returns customReportsFlow
            every { standardReports } returns standardReportsFlow
        }
        storageProviderMock = mock {
            every { get() } returns dataStoreFactoryMock.create("default")
            every { get(any()) } calls { (name: String) -> dataStoreFactoryMock.create(name) }
        }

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
        sut.setReportsOrder(emptyList())

        verifySuspend { storageProviderMock.get("reports_order") }
    }

    @Test
    fun `reports should combine standard and custom reports`() = runTest {
        val c1 = ReportPresenter(ReportClassType.DailyExpenses, UIText.None, UIText.None)
        val c2 = ReportPresenter(ReportClassType.AccountBalance, UIText.None, UIText.None)
        val s1 = ReportPresenter(ReportClassType.Projects, UIText.None, UIText.None)
        val s2 = ReportPresenter(ReportClassType.Tags, UIText.None, UIText.None)
        customReportsFlow.emit(listOf(c1, c2))
        standardReportsFlow.emit(listOf(s2, s1))

        // Skipping initial empty list
        val result = sut.reports.drop(1).first()

        assertSame(s2, result[0], "First item: second standard item")
        assertSame(s1, result[1], "Second item: first standard item")
        assertSame(c1, result[2], "Third item: first custom item")
        assertSame(c2, result[3], "Fourth item: second custom item")
    }
}
