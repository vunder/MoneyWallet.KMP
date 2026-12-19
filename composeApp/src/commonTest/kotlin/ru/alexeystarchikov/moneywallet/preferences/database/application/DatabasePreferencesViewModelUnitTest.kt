package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.sqlite.SQLiteStatement
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.Buffer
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
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.preferences.database.domain.RestoreSupportEmail
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DatabasePreferencesViewModelUnitTest {
    private lateinit var databasePrefsAccessorMock: DatabasePreferenceAccessor
    private lateinit var authenticatorMock: AuthLayerWrapper
    private lateinit var fileManagerMock: FileManager
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper
    private lateinit var backupJobMock: BackupBackgroundJob
    private lateinit var appServicesMock: AppServices

    private lateinit var sut: DatabasePreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        databasePrefsAccessorMock = mock(MockMode.autofill)
        authenticatorMock = mock {
            every { state } returns emptyFlow()
        }
        fileManagerMock = mock()
        databaseMock = mock {
            every { accountRepo } returns AccountRepository(mock(MockMode.autofill))
        }
        backgroundWorkerHelperMock = mock(MockMode.autofill)
        backupJobMock = mock()
        appServicesMock = mock(MockMode.autofill)

        sut = DatabasePreferencesViewModel(
            dbPreferenceAccessor = databasePrefsAccessorMock,
            syncPreferenceAccessor = mock(),
            appPreferenceAccessor = mock(),
            authenticator = authenticatorMock,
            database = databaseMock,
            workDb = mock {
                every { workDao } returns mock(MockMode.autofill)
            },
            platform = mock(MockMode.autofill),
            backupJob = backupJobMock,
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
    fun `empty backup file is reported as empty`() = runTest {
        every { fileManagerMock.getDatabasePath(any()) } returns Path(SystemTemporaryDirectory, "empty-backup-test.sqlite")

        sut.restoreBackup(readSize = { null }) { Buffer() }.join()

        assertEquals(DatabaseHelper.Error.EmptyFile, sut.dbRestoreError.value.error)
    }

    /** Shorter than the SQLite header, and than a block of an encrypted backup. */
    @Test
    fun `backup file of a few bytes is reported as not a database`() = runTest {
        every { fileManagerMock.getDatabasePath(any()) } returns Path(SystemTemporaryDirectory, "short-backup-test.sqlite")

        listOf(1, 14).forEach { size ->
            sut.restoreBackup(readSize = { size.toLong() }) {
                Buffer().apply { write(ByteArray(size)) }
            }.join()

            assertEquals(DatabaseHelper.Error.NotSqlite, sut.dbRestoreError.value.error, "$size bytes")
            assertEquals(size.toLong(), sut.dbRestoreError.value.backupSizeBytes)
        }
    }

    @Test
    fun `backup file which cannot be opened is reported`() = runTest {
        val failure = IOException("Permission denied")

        sut.restoreBackup(readSize = { null }) { throw failure }.join()

        assertEquals(DatabaseHelper.Error.NoAccess, sut.dbRestoreError.value.error)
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

    /** Always too long for the draft, so that the email has an attachment on every platform. */
    private fun longFailure(message: String) =
        IOException(message, IllegalStateException("x".repeat(RestoreSupportEmail.MAILTO_BODY_LIMIT)))

    @Test
    fun `support email shows picked file size when preparing the backup fails`() = runTest {
        every { fileManagerMock.getCachePath(any(), any()) } returns
                Path(SystemTemporaryDirectory, "restore-diagnostics-test.txt")
        sut.restoreBackup(readSize = { 4096 }) { throw longFailure("bad decrypt") }.join()

        sut.contactSupport().join()

        verify {
            appServicesMock.launchEmailWithAttachment(
                any(),
                any(),
                matches { "Backup size: 4096 bytes" in it },
                any()
            )
        }
    }

    @Test
    fun `support email shows unknown size when the picked file size cannot be read`() = runTest {
        every { fileManagerMock.getCachePath(any(), any()) } returns
                Path(SystemTemporaryDirectory, "restore-diagnostics-test.txt")
        val unreadableSizes = listOf<() -> Long?>({ -1 }, { throw IOException("no such file") })

        unreadableSizes.forEach { readSize ->
            sut.restoreBackup(readSize) { throw longFailure("no such file") }.join()
            sut.contactSupport().join()
        }

        verify(VerifyMode.exactly(2)) {
            appServicesMock.launchEmailWithAttachment(
                any(),
                any(),
                matches { "Backup size: unknown" in it },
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

    @Test
    fun `shrinkDatabase should call VACUUM over the db`() = runTest {
        val statementMock = mock<SQLiteStatement> {
            every { step() } returns true
        }
        everySuspend {
            databaseMock.statement(
                "VACUUM",
                any()
            )
        } calls { (_: String, block: SQLiteStatement.() -> Unit) -> block(statementMock) }

        sut.shrinkDatabase()

        verifySuspend { databaseMock.statement("VACUUM", any()) }
        verify(VerifyMode.exactly(1)) { statementMock.step() }
    }

    @Test
    fun `setResetSettings sshould call setResetDatabaseSettings`() = runTest {
        sut.setResetSettings("123").join()

        verifySuspend { databasePrefsAccessorMock.setResetDatabaseSettings("123") }
    }

    @Test
    fun `launchDatabaseBackup should cancel and then launche once`() = runTest {
        every { authenticatorMock.authHeader } returns "aabbcc"
        every { backupJobMock.cancelAllSingle() } returns Unit
        every { backupJobMock.launchOnce(any()) } returns Unit

        sut.launchDatabaseBackup()

        verify {
            backupJobMock.cancelAllSingle()
            backupJobMock.launchOnce("aabbcc")
        }
    }

    @Test
    fun `setAutoBackup should launch periodical when enabling`() = runTest {
        everySuspend { databasePrefsAccessorMock.setAutoBackup(any()) } returns Unit
        every { backupJobMock.launchPeriodically(any()) } returns Unit
        every { backupJobMock.cancelPeriodically() } returns Unit
        every { databasePrefsAccessorMock.autoBackupPeriodFlow } returns flowOf(DaysEnum.`7days`)

        sut.setAutoBackup(true).join()

        verifySuspend { databasePrefsAccessorMock.setAutoBackup(true) }
        verify { backupJobMock.launchPeriodically(DaysEnum.`7days`.days) }
        verify(VerifyMode.not) { backupJobMock.cancelPeriodically() }
    }

    @Test
    fun `setAutoBackup should cancel periodical when disabling`() = runTest {
        everySuspend { databasePrefsAccessorMock.setAutoBackup(any()) } returns Unit
        every { backupJobMock.launchPeriodically(any()) } returns Unit
        every { backupJobMock.cancelPeriodically() } returns Unit
        every { databasePrefsAccessorMock.autoBackupPeriodFlow } returns flowOf(DaysEnum.`7days`)

        sut.setAutoBackup(false).join()

        verifySuspend { databasePrefsAccessorMock.setAutoBackup(false) }
        verify(VerifyMode.not) { backupJobMock.launchPeriodically(any()) }
        verify { backupJobMock.cancelPeriodically() }
    }
}
