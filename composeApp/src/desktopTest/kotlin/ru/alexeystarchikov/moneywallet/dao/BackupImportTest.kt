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

    /**
     * Backups that already have SyncId must keep every record's values and links after import.
     * Row identity: old SyncId text == new binary id (Migration12 converts one into the other).
     */
    @Test
    fun importKeepsRecordValues() = runTest(timeout = 10.minutes) {
        val fixtures = File(FIXTURES_DIR).listFiles { f -> f.extension == "sqlite" }!!.sorted()
            .filter { f ->
                BundledSQLiteDriver().open(f.path).use { it.hasColumn("Transaction", "SyncId") }
            }
        assertTrue(fixtures.isNotEmpty(), "No fixtures with SyncId")

        val failures = withContext(Dispatchers.IO) {
            fixtures.map { fixture -> async {
            val startTime = Date().time
            val db = File(tempDir, "values-${fixture.name}").also { fixture.copyTo(it) }
            val before = BEFORE_QUERIES.mapValues { (_, sql) -> db.rows(sql) }
            val logger = RecordingCrashLogger()
            val error = DatabaseHelper.checkDatabase(
                Path(db.path),
                { Room.databaseBuilder<MoneyWalletDatabaseInternal>(db.path) },
                logger
            )
            if (!error.hasNoError()) {
                Log.d("importKeepsRecordValues", "[${fixture.name}]: ${Date().time - startTime}ms")
                return@async listOf("${fixture.name}: $error ${logger.errors}")
            }

            before.flatMap { (table, rowsBefore) ->
                val rowsAfter = db.rows(AFTER_QUERIES.getValue(table))
                // Rows with a NIL SyncId get a fresh id in Migration12, so they can't be matched by id
                val missing = rowsBefore.keys - rowsAfter.keys - NIL_ID
                val changed = rowsBefore.filter { (id, row) ->
                    val after = rowsAfter[id] ?: return@filter false
                    // Migration12 fills orphan links (null) with a generated uuid
                    row.size != after.size || row.indices.any { i ->
                        row[i] != after[i] && !(row[i] == null && after[i] != null && i in LINK_COLUMNS.getValue(
                            table
                        ))
                    }
                }
                buildList {
                    if (missing.isNotEmpty()) add("${fixture.name} $table: ${missing.size}/${rowsBefore.size} rows missing, e.g. ${missing.first()}")
                    if (changed.isNotEmpty()) add(
                        "${fixture.name} $table: ${changed.size}/${rowsBefore.size} rows changed, e.g. " +
                                changed.entries.take(2)
                                    .joinToString { (id, row) -> "$id $row -> ${rowsAfter[id]}" }
                    )
                }
            }.also {
                Log.d("importKeepsRecordValues", "[${fixture.name}]: ${Date().time - startTime}ms")
            }
        } }.awaitAll() }.flatten()
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    /** First column is the row key, the rest are the compared values (all read as text). */
    private fun File.rows(sql: String): Map<String, List<String?>> =
        BundledSQLiteDriver().open(path).use { c ->
            c.prepare(sql).use { st ->
                buildMap {
                    while (st.step()) {
                        val values = (0 until st.getColumnCount()).map {
                            if (st.isNull(it)) null else st.getText(it)
                        }
                        put(values.first()!!, values.drop(1))
                    }
                }
            }
        }

    private fun SQLiteConnection.hasColumn(table: String, column: String) =
        prepare("SELECT 1 FROM pragma_table_info('$table') WHERE name=?").use {
            it.bindText(1, column); it.step()
        }

    companion object {
        // Old schema: integer ids + SyncId text; links resolved to the linked row's SyncId
        private fun uuid(column: String) = "upper(replace($column, '-', ''))"
        private val BEFORE_QUERIES = mapOf(
            "Account" to "SELECT ${uuid("a.SyncId")}, a.Name, a.Type, a.IsOpen, ${uuid("c.SyncId")} FROM Account a LEFT JOIN Currency c ON c.CurrencyID = a.CurrencyCurrencyID",
            "Category" to "SELECT ${uuid("c.SyncId")}, c.Name, c.IsIncome, ${uuid("p.SyncId")} FROM Category c LEFT JOIN Category p ON p.CategoryID = c.ParentCategoryCategoryID",
            "Transaction" to "SELECT ${uuid("t.SyncId")}, t.Date, t.Amount, t.Memo, ${uuid("a.SyncId")}, ${
                uuid(
                    "c.SyncId"
                )
            } FROM `Transaction` t LEFT JOIN Account a ON a.AccountID = t.AccountAccountID LEFT JOIN Category c ON c.CategoryID = t.CategoryCategoryID",
            "Split" to "SELECT ${uuid("s.SyncId")}, s.Amount, ${uuid("t.SyncId")}, ${uuid("c.SyncId")} FROM Split s LEFT JOIN `Transaction` t ON t.TransactionID = s.ParentTransactionTransactionID LEFT JOIN Category c ON c.CategoryID = s.CategoryCategoryID",
        )

        private const val NIL_ID = "00000000000000000000000000000000"

        // Value indexes (after the key) where Migration12 may replace a null orphan link with a generated uuid
        private val LINK_COLUMNS = mapOf(
            "Account" to emptySet(),
            "Category" to emptySet(),
            "Transaction" to emptySet(),
            "Split" to setOf(1), // ParentTransactionTransactionID
        )

        // New schema: binary uuid ids (hex(NULL) is an empty string in SQLite)
        private val AFTER_QUERIES = mapOf(
            "Account" to "SELECT nullif(hex(AccountID), ''), Name, Type, IsOpen, nullif(hex(CurrencyCurrencyID), '') FROM Account",
            "Category" to "SELECT nullif(hex(CategoryID), ''), Name, IsIncome, nullif(hex(ParentCategoryCategoryID), '') FROM Category",
            "Transaction" to "SELECT nullif(hex(TransactionID), ''), Date, Amount, Memo, nullif(hex(AccountAccountID), ''), nullif(hex(CategoryCategoryID), '') FROM `Transaction`",
            "Split" to "SELECT nullif(hex(SplitID), ''), Amount, nullif(hex(ParentTransactionTransactionID), ''), nullif(hex(CategoryCategoryID), '') FROM Split",
        )

        // User data that must survive a migration
        private val DATA_TABLES = listOf(
            "Account", "Category", "Currency", "Project", "Receiver",
            "Transaction", "Split", "ScheduledTransaction", "Budget"
        )
    }
}
