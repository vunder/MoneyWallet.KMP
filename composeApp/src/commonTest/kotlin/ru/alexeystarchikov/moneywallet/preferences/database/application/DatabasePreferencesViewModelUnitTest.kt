package ru.alexeystarchikov.moneywallet.preferences.database.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DatabasePreferencesViewModelUnitTest {
    private lateinit var databasePrefsAccessorMock: DatabasePreferenceAccessor
    private lateinit var fileManagerMock: FileManager
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper
    private lateinit var appServicesMock: AppServices

    private lateinit var sut: DatabasePreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        databasePrefsAccessorMock = mock(MockMode.autofill)
        fileManagerMock = mock()
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountRepo } returns AccountRepository(mock(MockMode.autofill))
        }
        backgroundWorkerHelperMock = mock(MockMode.autofill)
        appServicesMock = mock(MockMode.autofill)

        sut = DatabasePreferencesViewModel(
            dbPreferenceAccessor = databasePrefsAccessorMock,
            syncPreferenceAccessor = mock(),
            appPreferenceAccessor = mock(),
            authenticator = mock(MockMode.autofill),
            database = databaseMock,
            workDb = mock {
                every { workDao } returns mock(MockMode.autofill)
            },
            platform = mock<Platform>(MockMode.autofill),
            backupJob = mock(),
            fileManager = fileManagerMock,
            dbBuilderFactory = mock(),
            appServices = appServicesMock,
            backgroundWorkerHelper = backgroundWorkerHelperMock,
            customReportStorageProvider = mock(),
            preferencesToRestore = emptyList(),
            dashboardStorage = mock(),
            widgetHelper = mock(),
            crashLogger = mock(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setAutoRunDatabaseCheck should set preference value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setAutoRunDatabaseCheck(value).join()

            verifySuspend { databasePrefsAccessorMock.setAutoRunDatabaseCheck(value) }
        }
    }

    @Test
    fun `runMaintenance should call runDatabaseMaintenance`() = runTest {
        sut.runMaintenance()

        verifySuspend { backgroundWorkerHelperMock.runDatabaseMaintenance(false) }
    }

    @Test
    fun `runMaintenancePeriodically should call runDatabaseMaintenancePeriodically`() = runTest {
        sut.runMaintenancePeriodically()

        verifySuspend { backgroundWorkerHelperMock.runDatabaseMaintenancePeriodically() }
    }

    @Test
    fun `cancelMaintenancePeriodically should call cancelDatabaseMaintenancePeriodically`() =
        runTest {
            sut.cancelMaintenancePeriodically()

            verifySuspend { backgroundWorkerHelperMock.cancelDatabaseMaintenancePeriodically() }
        }

    @Test
    fun `restore failure is classified with its cause`() = runTest {
        val failure = IOException("write failed: ENOSPC (No space left on device)")
        every { fileManagerMock.getFileSize(any()) } returns 10
        every { fileManagerMock.getDatabasePath(any()) } throws failure

        var result: Boolean? = null
        sut.restoreDatabase("temp.sqlite") { result = it }.join()

        assertEquals(false, result)
        assertEquals(DatabaseHelper.Error.InsufficientStorage, sut.dbRestoreError.value.error)
        assertEquals(failure, sut.dbRestoreError.value.cause)
    }

    @Test
    fun `contactSupport opens support email draft with diagnostics`() = runTest {
        every { fileManagerMock.getFileSize(any()) } returns 10
        every { fileManagerMock.getDatabasePath(any()) } throws IOException("Permission denied")
        every { fileManagerMock.getCachePath(any(), any()) } returns
                Path(SystemTemporaryDirectory, "restore-diagnostics-test.txt")
        sut.restoreDatabase("temp.sqlite") {}.join()

        sut.contactSupport().join()

        verify {
            appServicesMock.launchEmailWithAttachment(
                "support@money-wallet.net",
                "Database restore error — ${BuildKonfig.VERSION_NAME}",
                any(),
                any()
            )
        }
    }

    @Test
    fun `databaseFileSize should get file for database and its size`() {
        val path = Path("foo")
        every { fileManagerMock.getDatabasePath(any()) } returns path
        every { fileManagerMock.getFileSize(any()) } returns 5678

        val result = sut.databaseFileSize()

        assertEquals(5678, result)
        verify {
            fileManagerMock.getDatabasePath("moneywallet.sqlite")
            fileManagerMock.getFileSize("foo")
        }
    }
}
