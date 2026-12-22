package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.io.IOException
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.services.TempFileSaver
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AndroidSaveFileDialogUnitTest {
    private val dir: File = createTempDirectory("save-dialog-test").toFile()
    private val tempFile = File(dir, "temp.sqlite").apply { writeText("content") }
    private val target = File(dir, "chosen.sqlite")
    private val now = LocalDateTime(2026, 12, 22, 10, 20, 30)
    private val preferences = mock<DatabasePreferenceAccessor>(MockMode.autofill)
    private val errors = mutableListOf<String>()
    private val opened = mutableListOf<PendingSave>()

    /** Everything that lives as long as the app process. */
    private inner class Process {
        val dialog = AndroidSaveFileDialog { source, target ->
            File(source.toString()).copyTo(File(target), overwrite = true)
        }
        val saver = TempFileSaver(
            dialog = dialog,
            databasePreferences = preferences,
            timeService = mock<TimeService>(MockMode.autofill) {
                every { getLocalDateTime() } returns now
            },
            crashLogger = mock(MockMode.autofill),
            showError = { errors.add(it) }
        )

        fun save(scope: CoroutineScope, kind: SavedFileKind) =
            scope.async(Dispatchers.Main) { saver.save(Path(tempFile.path), kind) }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        dir.deleteRecursively()
    }

    private fun verifyBackupDateSet(times: Int) = verifySuspend(VerifyMode.exactly(times)) {
        preferences.setLastBackupDate(any())
    }

    @Test
    fun `backup should be saved when a recreated activity delivers the result`() = runTest {
        val process = Process()
        val firstActivity = AndroidSaveFileDialog.Host { opened.add(it) }
        process.dialog.attach(firstActivity)
        val saved = process.save(this, SavedFileKind.Backup)
        process.dialog.detach(firstActivity)
        process.dialog.attach { opened.add(it) }

        process.dialog.onResult(opened.single(), target.path, process.saver)

        assertTrue(saved.await())
        assertEquals("content", target.readText())
        assertFalse(tempFile.exists())
        verifyBackupDateSet(1)
    }

    @Test
    fun `dialog should wait for a resumed activity`() = runTest {
        val process = Process()
        val saved = process.save(this, SavedFileKind.Export)
        assertEquals(emptyList(), opened)

        process.dialog.attach { opened.add(it) }
        process.dialog.onResult(opened.single(), target.path, process.saver)

        assertTrue(saved.await())
        assertEquals("content", target.readText())
    }

    @Test
    fun `backup should be saved after the app was killed`() = runTest {
        val process = Process()

        process.dialog.onResult(
            PendingSave(Path(tempFile.path), SavedFileKind.Backup), target.path, process.saver
        )

        assertEquals("content", target.readText())
        assertFalse(tempFile.exists())
        verifyBackupDateSet(1)
    }

    @Test
    fun `export saved after the app was killed should not update the last backup date`() = runTest {
        val process = Process()

        process.dialog.onResult(
            PendingSave(Path(tempFile.path), SavedFileKind.Export), target.path, process.saver
        )

        assertEquals("content", target.readText())
        assertFalse(tempFile.exists())
        verifyBackupDateSet(0)
    }

    @Test
    fun `cancel after the app was killed should only delete the temp file`() = runTest {
        val process = Process()

        process.dialog.onResult(
            PendingSave(Path(tempFile.path), SavedFileKind.Backup), null, process.saver
        )

        assertFalse(target.exists())
        assertFalse(tempFile.exists())
        assertEquals(emptyList(), errors)
        verifyBackupDateSet(0)
    }

    @Test
    fun `saves waiting for the same activity should open their dialogs one by one`() = runTest {
        val process = Process()
        val export = File(dir, "export.csv").apply { writeText("export") }
        val exportTarget = File(dir, "chosen.csv")
        val activity = AndroidSaveFileDialog.Host { opened.add(it) }
        val backupSaved = process.save(this, SavedFileKind.Backup)
        val exportSaved = async(Dispatchers.Main) {
            process.saver.save(Path(export.path), SavedFileKind.Export)
        }

        process.dialog.attach(activity)
        assertEquals(listOf(SavedFileKind.Backup), opened.map { it.kind })
        process.dialog.onResult(opened[0], target.path, process.saver)
        process.dialog.attach(activity)
        process.dialog.onResult(opened[1], exportTarget.path, process.saver)

        assertTrue(backupSaved.await())
        assertTrue(exportSaved.await())
        assertEquals("content", target.readText())
        assertEquals("export", exportTarget.readText())
    }

    @Test
    fun `failure to open the dialog should show an error and delete the temp file`() = runTest {
        val process = Process()
        process.dialog.attach { throw IOException("no file picker") }

        assertFalse(process.save(this, SavedFileKind.Export).await())

        assertEquals(listOf("Error saving file\nno file picker"), errors)
        assertFalse(tempFile.exists())
    }
}
