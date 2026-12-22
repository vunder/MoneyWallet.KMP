package ru.alexeystarchikov.moneywallet.services

import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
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

    private fun saver(dialog: SaveFileDialog) =
        TempFileSaver(dialog, mock(MockMode.autofill)) { errors.add(it) }

    @AfterTest
    fun tearDown() {
        SystemFileSystem.delete(Path(tempFile, "child"), mustExist = false)
        SystemFileSystem.delete(tempFile, mustExist = false)
    }

    @Test
    fun `save should report success and delete the temp file`() = runTest {
        assertTrue(saver { true }.save(tempFile, "Error"))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `cancelled dialog should delete the temp file without an error`() = runTest {
        assertFalse(saver { false }.save(tempFile, "Error"))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }

    @Test
    fun `failed dialog or write should show an error and delete the temp file`() = runTest {
        assertFalse(saver { throw IOException("disk full") }.save(tempFile, "Error"))

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(listOf("Error\ndisk full"), errors)
    }

    @Test
    fun `failed temp file deletion should not be shown as a save error`() = runTest {
        // A folder with content can't be deleted
        SystemFileSystem.delete(tempFile)
        SystemFileSystem.createDirectories(Path(tempFile, "child"))

        assertTrue(saver { true }.save(tempFile, "Error"))

        assertEquals(emptyList(), errors)
    }

    @Test
    fun `cancellation should be rethrown without an error and delete the temp file`() = runTest {
        assertFailsWith<CancellationException> {
            saver { throw CancellationException("closed") }.save(tempFile, "Error")
        }

        assertFalse(SystemFileSystem.exists(tempFile))
        assertEquals(emptyList(), errors)
    }
}
