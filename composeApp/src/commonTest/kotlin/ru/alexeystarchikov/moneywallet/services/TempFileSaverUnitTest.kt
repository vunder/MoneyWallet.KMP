package ru.alexeystarchikov.moneywallet.services

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class TempFileSaverUnitTest {
    private val tempFile = Path(SystemTemporaryDirectory, "saver-${Uuid.random()}.sqlite")
        .also { SystemFileSystem.sink(it).close() }
    private val errors = mutableListOf<String>()

    private val now = LocalDateTime(2026, 12, 22, 10, 20, 30)
    private val preferences = mock<DatabasePreferenceAccessor>(MockMode.autofill)

    private fun saver(dialog: SaveFileDialog) = TempFileSaver(
        dialog = dialog,
        databasePreferences = preferences,
        timeService = mock<TimeService>(MockMode.autofill) {
            every { getLocalDateTime() } returns now
        },
        crashLogger = mock(MockMode.autofill),
        showError = { errors.add(it) }
    )

    private fun verifyBackupDateNotSet() = verifySuspend(VerifyMode.not) {
        preferences.setLastBackupDate(any())
    }

    @AfterTest
    fun tearDown() {
        SystemFileSystem.delete(Path(tempFile, "child"), mustExist = false)
        SystemFileSystem.delete(tempFile, mustExist = false)
    }

    @Test
    fun `save should report success and delete the temp file`() = runTest {
        assertTrue(saver { _, _ -> true }.save(tempFile, SavedFileKind.Export))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `cancelled dialog should delete the temp file without an error`() = runTest {
        assertFalse(saver { _, _ -> false }.save(tempFile, SavedFileKind.Export))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `failed dialog or write should show an error and delete the temp file`() = runTest {
        assertFalse(saver { _, _ -> throw IOException("disk full") }.save(tempFile, SavedFileKind.Export))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(listOf("Error saving file\ndisk full"), errors)
    }

    @Test
    fun `failed temp file deletion should not be shown as a save error`() = runTest {
        // A folder with content can't be deleted
        SystemFileSystem.delete(tempFile)
        SystemFileSystem.createDirectories(Path(tempFile, "child"))

        assertTrue(saver { _, _ -> true }.save(tempFile, SavedFileKind.Export))

        assertEquals(emptyList(), errors)
    }

    @Test
    fun `cancellation should be rethrown without an error and delete the temp file`() = runTest {
        assertFailsWith<CancellationException> {
            saver { _, _ -> throw CancellationException("closed") }.save(tempFile, SavedFileKind.Export)
        }

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `saved backup should update the last backup date`() = runTest {
        assertTrue(saver { _, _ -> true }.save(tempFile, SavedFileKind.Backup))

        verifySuspend(VerifyMode.exactly(1)) { preferences.setLastBackupDate(now) }
    }

    @Test
    fun `saved export should not update the last backup date`() = runTest {
        assertTrue(saver { _, _ -> true }.save(tempFile, SavedFileKind.Export))

        verifyBackupDateNotSet()
    }

    @Test
    fun `cancelled or failed backup should not update the last backup date`() = runTest {
        saver { _, _ -> false }.save(tempFile, SavedFileKind.Backup)
        saver { _, _ -> throw IOException("disk full") }.save(tempFile, SavedFileKind.Backup)

        verifyBackupDateNotSet()
        assertEquals(listOf("Error saving backup\ndisk full"), errors)
    }

    @Test
    fun `failed update of the last backup date should not be shown as a save error`() = runTest {
        everySuspend { preferences.setLastBackupDate(any()) } throws IOException("no space")

        assertTrue(saver { _, _ -> true }.save(tempFile, SavedFileKind.Backup))

        assertEquals(emptyList(), errors)
    }
}
