package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.room3.RoomRawQuery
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ServiceDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDao
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.SqlSequence
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.preferences.database.domain.RestoreSupportEmail
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class DatabasePreferencesViewModelUnitTest {
    private lateinit var databasePrefsAccessorMock: DatabasePreferenceAccessor
    private lateinit var authenticatorMock: AuthLayerWrapper
    private lateinit var fileManagerMock: FileManager
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper
    private lateinit var backupJobMock: BackupBackgroundJob
    private lateinit var appServicesMock: AppServices
    private lateinit var syncPrefsAccessorMock: SynchronizationPreferenceAccessor
    private lateinit var appPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var dashboardStorageMock: DashboardTotalsStorage
    private lateinit var accountDaoMock: AccountDao
    private lateinit var serviceDaoMock: ServiceDao
    private lateinit var workDaoMock: WorkDao
    private lateinit var platformMock: Platform

    private lateinit var sut: DatabasePreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        databasePrefsAccessorMock = mock(MockMode.autofill)
        authenticatorMock = mock {
            every { state } returns emptyFlow()
        }
        fileManagerMock = mock()
        accountDaoMock = mock(MockMode.autofill)
        serviceDaoMock = mock(MockMode.autofill)
        workDaoMock = mock(MockMode.autofill)
        platformMock = mock(MockMode.autofill)
        syncPrefsAccessorMock = mock(MockMode.autofill) {
            every { syncEnabledFlow } returns flowOf(false)
        }
        appPrefsAccessorMock = mock(MockMode.autofill)
        dashboardStorageMock = mock(MockMode.autofill)
        databaseMock = mock {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { serviceDao } returns serviceDaoMock
            every { close() } returns Unit
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body() }
            everySuspend { statement(any(), any()) } returns Unit
        }
        backgroundWorkerHelperMock = mock(MockMode.autofill)
        backupJobMock = mock()
        appServicesMock = mock(MockMode.autofill)

        createSut()
    }

    /** The view model takes its flows when created: call again after stubbing another flow. */
    private fun createSut() {
        sut = DatabasePreferencesViewModel(
            dbPreferenceAccessor = databasePrefsAccessorMock,
            syncPreferenceAccessor = syncPrefsAccessorMock,
            appPreferenceAccessor = appPrefsAccessorMock,
            authenticator = authenticatorMock,
            database = databaseMock,
            workDb = mock {
                every { workDao } returns workDaoMock
            },
            platform = platformMock,
            backupJob = backupJobMock,
            fileManager = fileManagerMock,
            dbBuilderFactory = mock(),
            appServices = appServicesMock,
            backgroundWorkerHelper = backgroundWorkerHelperMock,
            customReportStorageProvider = mock(),
            preferencesToRestore = emptyList(),
            dashboardStorage = dashboardStorageMock,
            widgetHelper = mock(),
            crashLogger = mock(MockMode.autofill),
            dataStoreFactory = mock(MockMode.autofill),
            syncStatusProvider = mock(MockMode.autofill)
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

    @Test
    fun `setAutoBackupPeriod should save period and reschedule backup`() = runTest {
        every { backupJobMock.launchPeriodically(any()) } returns Unit

        sut.setAutoBackupPeriod(DaysEnum.`7days`).join()

        verifySuspend { databasePrefsAccessorMock.setAutoBackupPeriod(DaysEnum.`7days`) }
        verify { backupJobMock.launchPeriodically(DaysEnum.`7days`.days) }
    }

    @Test
    fun `setAuthProvider should set preference value`() = runTest {
        CloudStorageAuthProvider.entries.forEach { value ->
            sut.setAuthProvider(value).join()

            verifySuspend { databasePrefsAccessorMock.setAutoBackupAuthProvider(value) }
        }
    }

    @Test
    fun `state flows should expose stored values`() = runTest {
        every { databasePrefsAccessorMock.autoBackupFlow } returns flowOf(true)
        every { databasePrefsAccessorMock.autoBackupAuthProviderFlow } returns
                flowOf(CloudStorageAuthProvider.Yandex)
        every { databasePrefsAccessorMock.autoBackupPeriodFlow } returns flowOf(DaysEnum.`7days`)
        every { databasePrefsAccessorMock.autoRunDatabaseCheckFlow } returns flowOf(false)
        every { databasePrefsAccessorMock.resetDatabaseSettingsFlow } returns flowOf("foo")
        every { authenticatorMock.state } returns flowOf(AuthState.SignedIn)
        createSut()

        // Waits for the stored value, which differs from the initial one
        sut.autoBackup.first { it }
        sut.authProvider.first { it == CloudStorageAuthProvider.Yandex }
        sut.autoBackupPeriod.first { it == DaysEnum.`7days` }
        sut.autoRunDatabaseCheck.first { !it }
        sut.signedIn.first { it == AuthState.SignedIn }
        assertEquals("foo", sut.resetSettings.first())
    }

    @Test
    fun `hasAccountsFlow should tell whether there are accounts`() = runTest {
        listOf(emptyList(), listOf(Account())).forEach { accounts ->
            every { accountDaoMock.all } returns flowOf(accounts)
            every { databaseMock.accountRepo } returns AccountRepository(accountDaoMock)
            createSut()

            assertEquals(accounts.isNotEmpty(), sut.hasAccountsFlow.first())
        }
    }

    @Test
    fun `lastBackupDateFlow should format the stored date`() = runTest {
        givenBackupDates(
            stored = LocalDateTime(2026, 12, 2, 10, 20, 30),
            workLog = LocalDateTime(2024, 3, 5, 14, 7, 9)
        )

        assertEquals("02 month12 2026 10:20:30", sut.lastBackupDateFlow.first())
    }

    @Test
    fun `lastBackupDateFlow should fall back to the work log when no date is stored`() = runTest {
        givenBackupDates(stored = null, workLog = LocalDateTime(2024, 3, 5, 14, 7, 9))

        assertEquals("05 month3 2024 14:07:09", sut.lastBackupDateFlow.first())
    }

    @Test
    fun `lastBackupDateFlow should be null when there was no backup`() = runTest {
        givenBackupDates(stored = null, workLog = null)

        assertNull(sut.lastBackupDateFlow.first())
    }

    private fun givenBackupDates(stored: LocalDateTime?, workLog: LocalDateTime?) {
        every { platformMock.getShortMonthNames() } returns (1..12).map { "month$it" }
        every { databasePrefsAccessorMock.lastBackupDateFlow } returns flowOf(stored)
        every {
            workDaoMock.lastSuccessfulTaskWork("ru.alexeystarchikov.moneywallet.services.BackupWorker")
        } returns flowOf(workLog?.let { Work(startDate = it) })
        createSut()
    }

    private suspend fun initCloudStorage(states: Flow<AuthState>): Boolean {
        everySuspend { authenticatorMock.initialize(any()) } returns true
        every { authenticatorMock.state } returns states
        return sut.initCloudStorage(forceSignIn = false)
    }

    @Test
    fun `initCloudStorage should wait for the final sign-in state`() = runTest {
        assertEquals(true, initCloudStorage(flowOf(AuthState.None, AuthState.SigningIn, AuthState.SignedIn)))
        assertEquals(false, initCloudStorage(flowOf(AuthState.GettingApp, AuthState.NeedToSignIn)))

        verifySuspend { authenticatorMock.initialize(false) }
    }

    @Test
    fun `initCloudStorage should return false when authentication fails`() = runTest {
        assertFalse(initCloudStorage(flow { throw IOException("no network") }))
    }

    @Test
    fun `cloudSignOut should return the sign-out result`() = runTest {
        every { authenticatorMock.signOut() } returns flowOf(true)
        assertEquals(true, sut.cloudSignOut())

        every { authenticatorMock.signOut() } returns emptyFlow()
        assertNull(sut.cloudSignOut())
    }

    @Test
    fun `short diagnostics are sent in the email body without attachment`() = runTest {
        every { fileManagerMock.getDatabasePath(any()) } returns
                Path(SystemTemporaryDirectory, "support-email-test.sqlite")
        sut.restoreBackup(readSize = { 0 }) { Buffer() }.join()

        sut.contactSupport().join()

        verify {
            appServicesMock.launchEmail("support@money-wallet.net", any(), matches { "Error: EmptyFile" in it })
        }
        verify(VerifyMode.not) { appServicesMock.launchEmailWithAttachment(any(), any(), any(), any()) }
    }

    @Test
    fun `dismissing an error of an untouched database clears it without restart`() = runTest {
        sut.restoreBackup(readSize = { null }) { throw IOException("Permission denied") }.join()

        sut.onRestoreErrorDismissed()

        assertEquals(DatabasePreferencesViewModel.RestoreError.NoError, sut.dbRestoreError.value)
        verify(VerifyMode.not) { appServicesMock.restartApp() }
    }

    /** Runs a reset and returns the SQL it executed, with the bound table name in place of "?". */
    private suspend fun resetSql(configure: DatabaseResetHelper.() -> Unit): List<String> {
        val executed = mutableListOf<String>()
        every { fileManagerMock.getDatabasePath(any()) } returns Path("unused")
        everySuspend { serviceDaoMock.exec(any()) } calls { (query: RoomRawQuery) ->
            var sql = query.sql
            val statement = mock<SQLiteStatement>(MockMode.autofill) {
                every { bindText(any(), any()) } calls { (_: Int, value: String) -> sql = sql.replace("?", value) }
            }
            query.getBindingFunction()(statement)
            executed += sql
            0
        }
        sut.resetDatabase(DatabaseResetHelper().apply(configure)).join()
        return executed
    }

    private fun List<String>.clearedTables() =
        mapNotNull { Regex("DELETE FROM `(.+)`").matchEntire(it)?.groupValues?.get(1) }.toSet()

    private fun List<String>.updates() =
        filter { it.startsWith("update", ignoreCase = true) && "sqlite_sequence" !in it }

    private fun verifyRestarted() {
        verifySuspend {
            syncPrefsAccessorMock.setSyncEnabled(false)
            syncPrefsAccessorMock.setAutoSyncEnabled(false)
            dashboardStorageMock.reset()
            appPrefsAccessorMock.readyToRestore()
            appServicesMock.restartApp()
        }
    }

    @Test
    fun `reset of all data deletes the database file`() = runTest {
        val path = Path(SystemTemporaryDirectory, "reset-${Uuid.random()}.sqlite")
        SystemFileSystem.sink(path).close()
        every { fileManagerMock.getDatabasePath("moneywallet.sqlite") } returns path

        sut.resetDatabase(DatabaseResetHelper().apply { allData = true }).join()

        assertFalse(SystemFileSystem.exists(path))
        verify { databaseMock.close() }
        verifyRestarted()
    }

    @Test
    fun `reset of every kind of data clears all their tables`() = runTest {
        val sql = resetSql {
            accountsData = true
            groupsData = true
            transactionsData = true
            imagesData = true
            receiversData = true
            categoriesData = true
            projectsData = true
            scheduleData = true
            budgetsData = true
            currenciesData = true
        }

        assertEquals(
            setOf(
                "BudgetCategory", "BudgetAccount", "BudgetProject", "BudgetReceiver", "BudgetTag", "Budget",
                "Receiver", "Category", "Project",
                "TransactionImage", "TransactionLocation", "Split", "Transaction",
                "HistoryScheduledSplit", "HistoryScheduledTransaction", "ScheduledSplit", "ScheduledTransaction",
                "AccountGroupPair", "AccountsGroup", "Account", "CurrencyRate", "Currency"
            ),
            sql.clearedTables()
        )
        verifySuspend {
            appPrefsAccessorMock.setBudgetsOrder(emptyList())
            appPrefsAccessorMock.setAccountsOrder(emptyList())
        }
        verify(VerifyMode.not) { databaseMock.close() }
        verifyRestarted()
    }

    @Test
    fun `reset of categories with projects and receivers unlinks kept transactions`() = runTest {
        val sql = resetSql {
            categoriesData = true
            projectsData = true
            receiversData = true
        }

        assertEquals(setOf("Receiver", "Category", "Project"), sql.clearedTables())
        assertEquals(
            listOf(
                "Update Split SET CategoryCategoryID=NULL, ProjectProjectID=NULL",
                "Update `Transaction` SET CategoryCategoryID=NULL, ProjectProjectID=NULL, ReceiverReceiverID=NULL",
                "UPDATE Receiver SET ParentReceiverReceiverID=NULL",
                "UPDATE Category SET ParentCategoryCategoryID=NULL",
                "UPDATE Project SET ParentProjectProjectID=NULL",
            ),
            sql.updates()
        )
    }

    @Test
    fun `reset of a single reference unlinks only its column`() = runTest {
        assertEquals(
            listOf(
                "Update `Transaction` SET ReceiverReceiverID=NULL",
                "UPDATE Receiver SET ParentReceiverReceiverID=NULL",
            ),
            resetSql { receiversData = true }.updates()
        )
        assertEquals(
            listOf(
                "Update Split SET ProjectProjectID=NULL",
                "Update `Transaction` SET ProjectProjectID=NULL",
                "UPDATE Project SET ParentProjectProjectID=NULL",
            ),
            resetSql { projectsData = true }.updates()
        )
    }

    @Test
    fun `reset of references with schedule unlinks scheduled transactions too`() = runTest {
        val references = resetSql {
            transactionsData = true
            scheduleData = true
            categoriesData = true
            projectsData = true
            receiversData = true
        }.updates()
        val receivers = resetSql {
            transactionsData = true
            scheduleData = true
            receiversData = true
        }.updates()
        val projects = resetSql {
            transactionsData = true
            scheduleData = true
            projectsData = true
        }.updates()

        assertEquals(
            listOf(
                "Update ScheduledSplit SET CategoryCategoryID=NULL, ProjectProjectID=NULL",
                "Update ScheduledTransaction SET CategoryCategoryID=NULL, ProjectProjectID=NULL, ReceiverReceiverID=NULL",
            ),
            references.take(2)
        )
        assertEquals("Update ScheduledTransaction SET ReceiverReceiverID=NULL", receivers.first())
        assertEquals(
            listOf(
                "Update ScheduledSplit SET ProjectProjectID=NULL",
                "Update ScheduledTransaction SET ProjectProjectID=NULL",
            ),
            projects.take(2)
        )
    }

    @Test
    fun `reset of transactions drops cached balances of kept accounts and budgets`() = runTest {
        val sql = resetSql { transactionsData = true }

        assertEquals(
            setOf("TransactionImage", "TransactionLocation", "Split", "Transaction"),
            sql.clearedTables()
        )
        assertEquals(
            listOf(
                "UPDATE `Transaction` SET OtherTransactionTransactionID=NULL",
                "UPDATE Account SET Balance=NULL;",
                "UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;",
            ),
            sql.updates()
        )
    }

    @Test
    fun `clearing a table resets its existing sequence or adds a missing one`() = runTest {
        everySuspend { serviceDaoMock.getSequence("TransactionImage") } returns null
        assertEquals(
            listOf(
                "DELETE FROM `TransactionImage`",
                "INSERT INTO sqlite_sequence (name, seq) VALUES (TransactionImage, 0)",
            ),
            resetSql { imagesData = true }
        )

        everySuspend { serviceDaoMock.getSequence("TransactionImage") } returns SqlSequence("TransactionImage", 5)
        assertEquals(
            listOf(
                "DELETE FROM `TransactionImage`",
                "UPDATE sqlite_sequence SET seq=0 WHERE name=TransactionImage",
            ),
            resetSql { imagesData = true }
        )
    }
}
