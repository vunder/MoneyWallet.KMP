package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.File
import java.util.Date
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class BackupImportTest : MigrationTestBase() {
    /** Real user backups must import through the same path the app uses, without losing rows. */
    @Test
    fun importsRealBackups() = runTest(timeout = 10.minutes) {
        val fixtures = File(FIXTURES_DIR).listFiles { f -> f.extension == "sqlite" }!!.sorted()
        assertTrue(fixtures.isNotEmpty(), "No fixtures in $FIXTURES_DIR")

        val failures = withContext(Dispatchers.IO) {
            fixtures.map { fixture -> async {
                val startTime = Date().time
                val db = File(tempDir, fixture.name).also { fixture.copyTo(it) }
                val countsBefore = db.rowCounts()
                val logger = RecordingCrashLogger()

                val error = DatabaseHelper.checkDatabase(
                    Path(db.path),
                    { Room.databaseBuilder<MoneyWalletDatabaseInternal>(db.path) },
                    logger
                )
                when {
                    !error.hasNoError() -> "${fixture.name}: $error ${logger.errors}"
                    else -> {
                        val countsAfter = db.rowCounts()
                        val lost =
                            countsBefore.filter { (table, count) -> (countsAfter[table] ?: 0) < count }
                        val version = db.query("PRAGMA user_version")
                        when {
                            version != DB_VERSION.toLong() -> "${fixture.name}: user_version=$version"
                            lost.isNotEmpty() -> "${fixture.name}: lost rows $lost -> ${countsAfter.filterKeys { it in lost }}"
                            else -> null
                        }
                    }
                }.also {
                    Log.d("importsRealBackups", "[${fixture.name}]: ${Date().time - startTime}ms")
                }
            } }.awaitAll() }.filterNotNull()
        assertEquals(emptyList(), failures, failures.joinToString("\n"))
    }

    private fun File.rowCounts(): Map<String, Long> = BundledSQLiteDriver().open(path).use { c ->
        DATA_TABLES.filter { c.hasTable(it) }
            .associateWith {
                c.prepare("SELECT COUNT(*) FROM `$it`").use { stmt -> stmt.step(); stmt.getLong(0) }
            }
    }

    private fun SQLiteConnection.hasTable(name: String) =
        prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?").use {
            it.bindText(1, name); it.step()
        }

    /** A backup with no AndroidVersion row must be migrated from its PRAGMA user_version, not treated as latest. */
    @Test
    fun checkDatabaseUsesUserVersionWhenNoAndroidVersion() = runTest {
        val file = File(tempDir, "migration-test.sqlite")
        helper.createDatabase(20).apply {
            // Non-Room backup: no room_master_table, empty Version table
            execSQL("DROP TABLE room_master_table")
            close()
        }

        val logger = RecordingCrashLogger()
        val error = DatabaseHelper.checkDatabase(
            Path(file.path),
            { Room.databaseBuilder<MoneyWalletDatabaseInternal>(file.path) },
            logger
        )

        assertTrue(error.hasNoError(), "$error ${logger.errors}")
        // Schema must match the latest exported one, i.e. migrations 20 -> DB_VERSION actually ran
        helper.runMigrationsAndValidate(DB_VERSION, emptyList()).close()
    }

    companion object {
        // User data that must survive a migration
        private val DATA_TABLES = listOf(
            "Account", "Category", "Currency", "Project", "Receiver",
            "Transaction", "Split", "ScheduledTransaction", "Budget"
        )
    }
}
