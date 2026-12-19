package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewModelScope
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSource
import kotlinx.io.files.Path
import kotlinx.io.readByteArray
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.milliseconds

/** Restoring a backup over real database files: the previous database must survive any failure. */
@OptIn(ExperimentalCoroutinesApi::class)
class DatabaseRestoreDbTest {
    private val dir: File = createTempDirectory("restore-test").toFile()
    private val current = File(dir, "moneywallet.sqlite")
    private val backup = File(dir, "temp.sqlite")

    private val databaseMock = mock<IMoneyWalletDatabase> {
        every { accountRepo } returns AccountRepository(mock(MockMode.autofill))
        every { close() } returns Unit
    }
    private val appPreferences = mock<ApplicationPreferenceAccessor>(MockMode.autofill)
    private val appServices = mock<AppServices>(MockMode.autofill)
    private val widgetHelper = mock<WidgetHelper>(MockMode.autofill)
    private val reportStorage = mock<CustomReportStorageProvider>()
    private var syncEnabled = true
    private var autoSyncEnabled = true
    private val syncPreferences = mock<SynchronizationPreferenceAccessor>(MockMode.autofill) {
        every { syncEnabledFlow } returns flowOf(true)
        every { autoSyncEnabledFlow } returns flowOf(true)
        everySuspend { setSyncEnabled(any()) } calls { (value: Boolean) -> syncEnabled = value }
        everySuspend { setAutoSyncEnabled(any()) } calls { (value: Boolean) -> autoSyncEnabled = value }
    }

    private val fileManager = mock<FileManager> {
        every { getDatabasePath(any()) } calls { (name: String) -> Path(dir.path, name) }
        every { getFileSize(any()) } calls { (path: String) -> File(path).length() }
        every { listFiles(any()) } calls { (path: String) -> File(path).list().orEmpty().toList() }
    }

    private lateinit var sut: DatabasePreferencesViewModel

    @BeforeTest
    fun setup() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        createDatabase(current, "current")
        createDatabase(backup, "backup")
        val reports = PreferenceDataStoreFactory.create { File(dir, "reports.preferences_pb") }
        every { reportStorage.get() } returns reports

        sut = DatabasePreferencesViewModel(
            dbPreferenceAccessor = mock(MockMode.autofill),
            syncPreferenceAccessor = syncPreferences,
            appPreferenceAccessor = appPreferences,
            authenticator = mock { every { state } returns emptyFlow() },
            database = databaseMock,
            workDb = mock { every { workDao } returns mock(MockMode.autofill) },
            platform = mock(MockMode.autofill),
            backupJob = mock(),
            fileManager = fileManager,
            dbBuilderFactory = mock {
                every { create(any()) } calls { (name: String) -> builder(File(dir, name)) }
            },
            appServices = appServices,
            backgroundWorkerHelper = mock(MockMode.autofill),
            customReportStorageProvider = reportStorage,
            preferencesToRestore = emptyList(),
            dashboardStorage = mock(MockMode.autofill),
            widgetHelper = widgetHelper,
            crashLogger = mock(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        dir.deleteRecursively()
    }

    @Test
    fun `successful restore replaces the database and leaves no temporary files`() = runTest {
        assertEquals(true, restore())

        assertEquals("backup", databaseName())
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }

    @Test
    fun `picked backup is restored whether it is encrypted or not`() = runTest {
        val plain = backup.readBytes()
        val encrypted = Buffer().also { getCrypto().encrypt(Buffer().apply { write(plain) }, it) }.readByteArray()

        listOf(plain, encrypted).forEach { bytes ->
            current.delete()
            backup.delete()
            createDatabase(current, "current")

            sut.restoreBackup { Buffer().apply { write(bytes) } }.join()

            assertEquals(DatabaseHelper.Error.NoError, sut.dbRestoreError.value.error)
            assertEquals("backup", databaseName())
            assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
        }
    }

    @Test
    fun `backup which cannot be read to the end leaves no temporary files`() = runTest {
        val start = Buffer().apply { write(backup.readBytes(), 0, 20_000) }
        backup.delete()

        sut.restoreBackup {
            object : RawSource by start {
                override fun readAtMostTo(sink: Buffer, byteCount: Long) =
                    start.readAtMostTo(sink, byteCount).also { if (it < 0) throw IOException("connection lost") }
            }
        }.join()

        assertEquals(DatabaseHelper.Error.DecryptionFailed, sut.dbRestoreError.value.error)
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    /** A decrypted copy of the user's data must not stay behind. */
    @Test
    fun `leaving the screen while the backup is copied leaves no temporary files`() = runTest {
        val bytes = backup.readBytes()
        backup.delete()

        sut.restoreBackup {
            sut.viewModelScope.cancel()
            Buffer().apply { write(bytes) }
        }.join()

        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
        assertPreviousDatabaseInUse()
    }

    @Test
    fun `another backup is ignored while one is being restored`() = runTest {
        val bytes = backup.readBytes()
        val copying = CompletableDeferred<Unit>()
        var isSecondOpened = false
        val first = sut.restoreBackup {
            runBlocking { copying.await() }
            Buffer().apply { write(bytes) }
        }

        val second = sut.restoreBackup {
            isSecondOpened = true
            Buffer()
        }
        copying.complete(Unit)
        listOf(first, second).joinAll()

        assertFalse(isSecondOpened)
        assertEquals("backup", databaseName())
    }

    @Test
    fun `backup which cannot be decrypted leaves no temporary files`() = runTest {
        backup.delete()

        sut.restoreBackup { Buffer().apply { write(ByteArray(1000) { 7 }) } }.join()

        assertFalse(sut.dbRestoreError.value.error.hasNoError())
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
        assertPreviousDatabaseInUse()
    }

    @Test
    fun `previous database stays when the backup cannot be moved into place`() = runTest {
        every { databaseMock.close() } calls { _ -> backup.delete(); Unit }

        assertEquals(false, restore())

        assertPreviousDatabaseInUse()
    }

    @Test
    fun `previous database stays when restoring preferences fails`() = runTest {
        every { reportStorage.get() } throws IOException("disk failure")

        assertEquals(false, restore())

        assertPreviousDatabaseInUse()
    }

    @Test
    fun `previous database stays when closing it fails`() = runTest {
        every { databaseMock.close() } throws IllegalStateException("busy")

        assertEquals(false, restore())

        assertPreviousDatabaseInUse()
    }

    /** Changes may still live in the write-ahead log, e.g. while a worker holds a connection. */
    @Test
    fun `previous database keeps its uncheckpointed changes after a failure`() = runTest {
        every { reportStorage.get() } throws IOException("disk failure")
        BundledSQLiteDriver().open(current.path).use { worker ->
            worker.execSQL("PRAGMA journal_mode=WAL")
            worker.execSQL("UPDATE Category SET Name='from wal' WHERE Name='current'")

            assertEquals(false, restore())

            assertEquals("from wal", databaseName())
        }
    }

    @Test
    fun `uncheckpointed changes of the previous database do not leak into the restored one`() = runTest {
        BundledSQLiteDriver().open(current.path).use { worker ->
            worker.execSQL("PRAGMA journal_mode=WAL")
            worker.execSQL("UPDATE Category SET Name='from wal' WHERE Name='current'")

            assertEquals(true, restore())

            assertEquals("backup", databaseName())
        }
    }

    /** The failed restore has closed the database, but the user must see the error first. */
    @Test
    fun `app restarts once the error is dismissed if the database was closed`() = runTest {
        every { reportStorage.get() } throws IOException("disk failure")
        restore()
        verify(VerifyMode.exactly(0)) { appServices.restartApp() }

        sut.onRestoreErrorDismissed()

        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }

    /** The dialog is gone with the screen, so nothing else would restart the app. */
    @Test
    fun `app restarts by itself if the screen was left during a failed restore`() = runTest {
        every { databaseMock.close() } calls { _ -> sut.viewModelScope.cancel() }
        every { reportStorage.get() } throws IOException("disk failure")

        restore()

        assertPreviousDatabaseInUse()
        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }

    @Test
    fun `failure to restart the app is not reported as a failed restore`() = runTest {
        every { appServices.restartApp() } throws IOException("cannot start a process")

        assertEquals(true, restore())

        assertEquals("backup", databaseName())
        assertEquals(DatabaseHelper.Error.NoError, sut.dbRestoreError.value.error)
    }

    @Test
    fun `failed restore leaves no temporary files`() = runTest {
        every { reportStorage.get() } throws IOException("disk failure")
        File(dir, "temp.sqlite-journal").writeText("leftover")

        assertEquals(false, restore())

        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    @Test
    fun `rejected backup leaves no temporary files`() = runTest {
        backup.writeText("definitely not a database")

        assertEquals(false, restore())

        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    @Test
    fun `app does not restart when the backup is rejected before closing the database`() = runTest {
        backup.writeText("definitely not a database")
        assertEquals(false, restore())

        sut.onRestoreErrorDismissed()

        verify(VerifyMode.exactly(0)) { appServices.restartApp() }
        assertEquals(DatabaseHelper.Error.NoError, sut.dbRestoreError.value.error)
        assertPreviousDatabaseInUse()
    }

    @Test
    fun `failure to update widgets does not undo a finished restore`() = runTest {
        everySuspend { widgetHelper.updateAllWidgets(any()) } throws IllegalStateException("no widgets")

        assertEquals(true, restore())

        assertEquals("backup", databaseName())
        verify(VerifyMode.exactly(1)) { appServices.restartApp() }
    }

    @Test
    fun `previous database is back at startup if the app was killed while restoring preferences`() = runTest {
        restoreAndKill()
        assertEquals("backup", databaseName())

        recover()

        assertEquals("current", databaseName())
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    @Test
    fun `previous database is back at startup if the app was killed before the backup was in place`() = runTest {
        restoreAndKill()
        undoMovingBackupIntoPlace()

        recover()

        assertEquals("current", databaseName())
    }

    /** The main file was already moved aside, its write-ahead log was not. */
    @Test
    fun `previous database keeps its uncheckpointed changes if the app was killed while moving it`() = runTest {
        BundledSQLiteDriver().open(current.path).use { worker ->
            worker.execSQL("PRAGMA journal_mode=WAL")
            worker.execSQL("UPDATE Category SET Name='from wal' WHERE Name='current'")
            restoreAndKill()
        }
        undoMovingBackupIntoPlace()
        File(dir, "moneywallet.sqlite.previous-wal").renameTo(File(dir, "moneywallet.sqlite-wal"))

        recover()

        assertEquals("from wal", databaseName())
    }

    @Test
    fun `previous database is back at startup if it could not be put back after a failure`() = runTest {
        every { reportStorage.get() } calls { _ ->
            dir.setWritable(false)
            throw IOException("disk failure")
        }
        assertEquals(false, restore())
        dir.setWritable(true)
        assertEquals("backup", databaseName())

        recover()

        assertEquals("current", databaseName())
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    @Test
    fun `leftover of a successful restore does not replace the restored database at startup`() = runTest {
        val leftover = current.readBytes()
        assertEquals(true, restore())
        File(dir, "moneywallet.sqlite.previous").writeBytes(leftover)

        recover()

        assertEquals("backup", databaseName())
        assertEquals(listOf("moneywallet.sqlite"), databaseFiles())
    }

    /** Opening the replacement or an empty database instead would lose whatever the user enters there. */
    @Test
    fun `startup fails while the previous database cannot be put back`() = runTest {
        restoreAndKill()
        dir.setWritable(false)
        try {
            assertFailsWith<IOException> { recover() }
        } finally {
            dir.setWritable(true)
        }

        recover()

        assertEquals("current", databaseName())
    }

    /** E.g. on desktop, the previous app process may still hold the files for a moment. */
    @Test
    fun `startup waits for files which are temporarily locked`() = runTest {
        restoreAndKill()
        dir.setWritable(false)
        launch {
            delay(300.milliseconds)
            dir.setWritable(true)
        }

        recover()

        assertEquals("current", databaseName())
    }

    @Test
    fun `startup without an interrupted restore keeps the database`() = runTest {
        recover()

        assertEquals("current", databaseName())
    }

    private suspend fun recover() = recoverInterruptedRestore(fileManager, mock(MockMode.autofill))

    /** Turns the state left by [restoreAndKill] into the one of an earlier kill. */
    private fun undoMovingBackupIntoPlace() {
        databaseFiles().filter { it.startsWith("moneywallet.sqlite-") }.forEach { File(dir, it).delete() }
        current.renameTo(backup)
    }

    /** Leaves the files as they were in the middle of the restore, right after the swap. */
    private suspend fun restoreAndKill() {
        val reports = reportStorage.get()
        var snapshot = emptyMap<String, ByteArray>()
        every { reportStorage.get() } calls { _ ->
            snapshot = databaseFiles().associateWith { File(dir, it).readBytes() }
            reports
        }
        restore()
        databaseFiles().forEach { File(dir, it).delete() }
        snapshot.forEach { (name, bytes) -> File(dir, name).writeBytes(bytes) }
    }

    private suspend fun restore(): Boolean? {
        var result: Boolean? = null
        sut.restoreDatabase("temp.sqlite") { result = it }.join()
        return result
    }

    private fun assertPreviousDatabaseInUse() {
        assertEquals("current", databaseName())
        assertEquals(emptyList(), databaseFiles().filter { "previous" in it })
        assertEquals(true, syncEnabled)
        assertEquals(true, autoSyncEnabled)
    }

    /** Without the lock files Room leaves next to its databases. */
    private fun databaseFiles() =
        dir.list().orEmpty().filter { "sqlite" in it && !it.endsWith(".lck") }.sorted()

    private fun builder(file: File) = Room.databaseBuilder<MoneyWalletDatabaseInternal>(file.path)

    private suspend fun createDatabase(file: File, name: String) {
        val db = MoneyWalletDatabase(MoneyWalletDatabaseInternal.createInstance(builder(file)))
        db.statement(
            "INSERT INTO Category (CategoryID, Name, FullName, IsIncome) VALUES (randomblob(16),'$name','marker',0)"
        ) { step() }
        db.close()
    }

    /** Name of the marker category, telling which database is in use. */
    private fun databaseName(): String? = BundledSQLiteDriver().open(current.path).use { connection ->
        connection.prepare("SELECT Name FROM Category WHERE FullName='marker'").use {
            if (it.step()) it.getText(0) else null
        }
    }
}
