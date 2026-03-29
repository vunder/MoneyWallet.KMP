package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.BeforeTest
import kotlin.test.Test

class ReportConfigLoaderImplUnitTest {
    private lateinit var storageProviderMock: CustomReportStorageProvider

    private lateinit var sut: ReportConfigLoaderImpl

    @BeforeTest
    fun setup() {
        storageProviderMock = mock()

        sut = ReportConfigLoaderImpl(storageProviderMock, mock())
    }

    @Test
    fun `save should get storage with 'Default' configuration name when configName is null`() =
        runTest {
            every { storageProviderMock.get(any()) } returns mock(MockMode.autofill)

            sut.save(
                ReportClassType.Tags,
                null,
                mock()
            )

            verifySuspend { storageProviderMock.get("Report_Tags_Default") }
        }

    @Test
    fun `save should get storage with 'Default' configuration name when configName is empty`() =
        runTest {
            every { storageProviderMock.get(any()) } returns mock(MockMode.autofill)

            sut.save(
                ReportClassType.Tags,
                "",
                mock()
            )

            verifySuspend { storageProviderMock.get("Report_Tags_Default") }
        }
}
