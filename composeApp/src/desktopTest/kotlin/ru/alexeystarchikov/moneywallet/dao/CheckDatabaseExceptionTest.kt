package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CheckDatabaseExceptionTest : MigrationTestBase() {
    private suspend fun check(file: File) = DatabaseHelper.checkDatabase(
        Path(file.path),
        { Room.databaseBuilder<MoneyWalletDatabaseInternal>(file.path) },
        RecordingCrashLogger()
    )

    /** Room refusing to open the backup must surface the real exception, not just an error code. */
    @Test
    fun roomOpenFailureCarriesException() = runTest {
        val file = File(tempDir, "migration-test.sqlite")
        helper.createDatabase(DB_VERSION).apply {
            execSQL("UPDATE room_master_table SET identity_hash = 'broken'")
            close()
        }

        val result = check(file)

        assertEquals(DatabaseHelper.Error.DatabaseQuery, result.error)
        assertNotNull(result.exception)
    }

    /** A failing migration must surface its exception. */
    @Test
    fun migrationFailureCarriesException() = runTest {
        val file = File(tempDir, "migration-test.sqlite")
        helper.createDatabase(20).apply {
            execSQL("DROP TABLE room_master_table")
            execSQL("DROP TABLE `Transaction`")
            close()
        }

        val result = check(file)

        assertEquals(DatabaseHelper.Error.RunMigration, result.error)
        assertNotNull(result.exception)
    }
}
