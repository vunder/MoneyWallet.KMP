package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.BeforeTest
import kotlin.test.Test

class ReportConfigLoaderImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var storageProviderMock: CustomReportStorageProvider

    private lateinit var sut: ReportConfigLoaderImpl

    @BeforeTest
    fun setup() {
        storageProviderMock = mock()

        sut = ReportConfigLoaderImpl(storageProviderMock)
    }

    @Test
    fun `save should get storage with 'Default' configuration name when configName is null`() =
        runTest {
            val storage = dataStoreFactoryMock.create("foo")
            every { storageProviderMock.get(any()) } returns storage

            sut.save(
                ReportClassType.Tags,
                null,
                ReportConfiguration(storage.data.first().toMutablePreferences())
            )

            verifySuspend { storageProviderMock.get("Report_Tags_Default") }
        }

    @Test
    fun `save should get storage with 'Default' configuration name when configName is empty`() =
        runTest {
            val storage = dataStoreFactoryMock.create("foo")
            every { storageProviderMock.get(any()) } returns storage

            sut.save(
                ReportClassType.Tags,
                "",
                ReportConfiguration(storage.data.first().toMutablePreferences())
            )

            verifySuspend { storageProviderMock.get("Report_Tags_Default") }
        }
}