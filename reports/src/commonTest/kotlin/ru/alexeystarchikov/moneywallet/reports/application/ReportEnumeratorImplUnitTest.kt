package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReportEnumeratorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var storageProviderMock: CustomReportStorageProvider

    private lateinit var sut: ReportEnumeratorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        storageProviderMock = mock {
            every { get() } returns dataStoreFactoryMock.create("default")
            every { get(any()) } calls { (name: String) -> dataStoreFactoryMock.create(name) }
        }

        sut = ReportEnumeratorImpl(storageProviderMock)
    }

    @Test
    fun `standardReports should not change order when order preferences are empty`() = runTest {
        val result = sut.standardReports.first()

        assertEquals(ReportClassType.NetWorth, result[0].reportType)
        assertEquals(ReportClassType.AccountBalance, result[1].reportType)
    }

    @Test
    fun `standardReports should change order`() = runTest {
        dataStoreFactoryMock.create("reports_order").edit { preferences ->
            preferences[intPreferencesKey(ReportClassType.NetWorth.name)] = 1
            preferences[intPreferencesKey(ReportClassType.AccountBalance.name)] = 0
        }
        val result = sut.standardReports.first()

        assertEquals(ReportClassType.NetWorth, result[1].reportType)
        assertEquals(ReportClassType.AccountBalance, result[0].reportType)
    }
}
