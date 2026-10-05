package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.room3.migration.Migration
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import org.junit.AfterClass
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.Uuid

class DatabaseMigrationTest {
    /** Every exported schema version must migrate to [DB_VERSION] and match the latest schema. */
    @Test
    fun migratesEverySchemaVersionToLatest() = runTest(timeout = 5.minutes) {
        val failures = (1 until DB_VERSION).mapNotNull { version ->
            val helper = MigrationTestHelper(
                schemaDirectoryPath = Paths.get(SCHEMAS_DIR),
                databasePath = File(tempDir, "schema-$version.sqlite").toPath(),
                driver = BundledSQLiteDriver(),
                databaseClass = MoneyWalletDatabaseInternal::class
            )
            runCatching {
                helper.createDatabase(version).close()
                helper.runMigrationsAndValidate(DB_VERSION, ALL_MIGRATIONS.toList()).close()
            }.exceptionOrNull()?.let { "$version -> $DB_VERSION: ${it.message}" }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    /** Real user backups must import through the same path the app uses, without losing rows. */
    @Test
    fun importsRealBackups() = runTest(timeout = 10.minutes) {
        val fixtures = File(FIXTURES_DIR).listFiles { f -> f.extension == "sqlite" }!!.sorted()
        assertTrue(fixtures.isNotEmpty(), "No fixtures in $FIXTURES_DIR")

        val failures = fixtures.mapNotNull { fixture ->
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
            }
        }
        assertEquals(emptyList(), failures, failures.joinToString("\n"))
    }

    private fun File.rowCounts(): Map<String, Long> = BundledSQLiteDriver().open(path).use { c ->
        DATA_TABLES.filter { c.hasTable(it) }
            .associateWith {
                c.prepare("SELECT COUNT(*) FROM `$it`").use { stmt -> stmt.step(); stmt.getLong(0) }
            }
    }

    private fun File.query(sql: String): Long =
        BundledSQLiteDriver().open(path).use { it.query(sql) }

    private fun SQLiteConnection.query(sql: String): Long =
        prepare(sql).use { it.step(); it.getLong(0) }

    private fun SQLiteConnection.hasTable(name: String) =
        prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?").use {
            it.bindText(1, name); it.step()
        }

    private class RecordingCrashLogger : CrashLogger {
        val errors = mutableListOf<String>()
        override fun d(source: String, message: String, props: Map<String, String>?) {}
        override fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
            errors += "$properties: $throwable"
        }

        override suspend fun logError(
            response: HttpResponse,
            source: String,
            additionalProperties: Map<String, String>?
        ) {
        }
    }

    private lateinit var helper: MigrationTestHelper
    private val migrations = ALL_MIGRATIONS.map { it as Migration }

    @BeforeTest
    fun setup() {
        helper = MigrationTestHelper(
            schemaDirectoryPath = Paths.get(SCHEMAS_DIR),
            databasePath = File(tempDir, "migration-test.sqlite").toPath(),
            driver = BundledSQLiteDriver(),
            databaseClass = MoneyWalletDatabaseInternal::class
        )
    }

    @AfterTest
    fun testTearDown() {
        val file = File(tempDir, "migration-test.sqlite")
        if (file.exists())
            file.delete()
    }

    @Test
    fun migrate1ToLatest() = runTest {
        helper.createDatabase(1).apply {
            // db has schema version 1. insert some data using SQL queries.
            // You cannot use DAO classes because they expect the latest schema.
            execSQL("select * from Account")
            execSQL("insert into Option (Name, Value) VALUES('foo', 'boo')")
            // Prepare for the next version.
            close()
        }

        helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
            close()
        }
    }

    @Test
    fun migrate2To5() = runTest {
        helper.createDatabase(2).apply {
            close()
        }

        helper.runMigrationsAndValidate(5, migrations).apply {
            close()
        }
    }

    //
//    @ParameterizedTest
//    @ValueSource(strings = ["accountsorder", "accountsontile"])
//    @DisplayName("Should keep items order when migrating list of ids")
//    fun uuidOrderInMigration12(optionName: String) {
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, Uuid.new().asString())
//            )
//            (1..6).forEach {
//                val guid = "$it" + emptyGuid().asString().substring(1)
//                execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
//            }
//            // Creating options
//            execSQL(
//                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
//                    Uuid.new().asString()
//                }')"
//            )
//            close()
//        }
//
//        var ids: List<String>
//        val accounts = hashMapOf<String, String>()
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            query("SELECT AccountID, Name FROM Account").use {
//                while (it.moveToNext())
//                    accounts[it.getString(1)] = it.getString(0)
//            }
//            val order = query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
//                it.moveToNext()
//                it.getString(0)
//            }
//            ids = order.split(",".toRegex())
//            close()
//        }
//
//        Assertions.assertEquals(6, ids.size, "Should migrate all accounts")
//        Assertions.assertEquals(accounts["Main1"], ids[3], "Account 1 should be in position 4")
//        Assertions.assertEquals(accounts["Main2"], ids[1], "Account 2 should be in position 2")
//        Assertions.assertEquals(accounts["Main3"], ids[0], "Account 3 should be in position 1")
//        Assertions.assertEquals(accounts["Main4"], ids[4], "Account 4 should be in position 5")
//        Assertions.assertEquals(accounts["Main5"], ids[5], "Account 5 should be in position 6")
//        Assertions.assertEquals(accounts["Main6"], ids[2], "Account 6 should be in position 3")
//    }
//
//    @ParameterizedTest
//    @ValueSource(strings = ["accountsorder", "accountsontile"])
//    @DisplayName("Should skip null uuid when migrating list of ids")
//    fun shouldSkipNullIdsInMigration12(optionName: String) {
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, Uuid.new().asString())
//            )
//            (1..3).forEach {
//                val guid = "$it" + emptyGuid().asString().substring(1)
//                execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
//            }
//            // Creating options
//            execSQL(
//                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
//                    Uuid.new().asString()
//                }')"
//            )
//            close()
//        }
//
//        var ids: List<String>
//        val accounts = hashMapOf<String, String>()
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            query("SELECT AccountID, Name FROM Account").use {
//                while (it.moveToNext())
//                    accounts[it.getString(1)] = it.getString(0)
//            }
//            val order = query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
//                it.moveToNext()
//                it.getString(0)
//            }
//            ids = order.split(",".toRegex())
//            close()
//        }
//
//        Assertions.assertEquals(3, ids.size, "Skip uuids for not existing accounts")
//    }
//
    @Test
    fun `uuidsForGroupViewInMigration12 - Should migrate uuid for groupsviewastiles`() = runTest {
        helper.createDatabase(11).apply {
            // Creating currency and accounts
            (1..6).forEach {
                val guid = "$it" + Uuid.NIL.toString().uppercase().substring(1)
                execSQL("INSERT INTO AccountsGroup (AccountsGroupID, Name, SyncId) VALUES ($it, 'Group$it', '$guid')")
            }
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.groupsviewastiles', '3=0&1=0&4=1&2=1&5=0&6=0', '${
                    Uuid.random().toString().uppercase()
                }')"
            )
            close()
        }

        var ids: List<List<String>>
        val accounts = hashMapOf<String, ByteArray>()
        helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
            prepare("SELECT AccountsGroupID, Name FROM AccountsGroup").use {
                while (it.step())
                    accounts[it.getText(1)] = it.getBlob(0)
            }
            val order =
                prepare("SELECT Value FROM Option WHERE Name='application.groupsviewastiles'").use {
                    it.step()
                    it.getText(0)
                }
            ids = order.split("&".toRegex()).map { it.split("=".toRegex()) }
            close()
        }

        assertEquals(6, ids.size, "Should migrate all groups")
        ids.forEach { pair ->
            assertTrue(
                accounts.any { it.value.contentEquals(Uuid.parse(pair[0]).toByteArray()) },
                "Should migrate for group ${pair[0]} (item ${ids.indexOf(pair)})"
            )
        }
    }
//
//    @ParameterizedTest
//    @DisplayName("Should migrate id in options")
//    @ValueSource(
//        strings = [
//            "lastusedaccountid",
//            "lastusedcategoryid",
//            "lastusedtransferaccountid",
//            "lastusedprojectid",
//            "quickinputaccountid"
//        ]
//    )
//    fun shouldMigrateIdInMigration12(optionName: String) {
//        val guid = Uuid.new().asString()
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, guid)
//            )
//            execSQL(
//                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
//                arrayOf(1, "Main", 0, 1, 1, 0, guid)
//            )
//            execSQL(
//                "INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (?,?,?,?)",
//                arrayOf(1, "Category", 1, guid)
//            )
//            execSQL(
//                "INSERT INTO Project (ProjectID, Name, SyncId) VALUES (?,?,?)",
//                arrayOf(1, "Project", guid)
//            )
//            // Creating options
//            execSQL(
//                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '1', '${
//                    Uuid.new().asString()
//                }')"
//            )
//            close()
//        }
//
//        var optionValue: String
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            optionValue =
//                query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
//                    it.moveToNext()
//                    it.getString(0)
//                }
//            close()
//        }
//
//        Assertions.assertEquals(guid, optionValue)
//    }
//
//    @ParameterizedTest
//    @DisplayName("Should remove option when id not mapped")
//    @ValueSource(
//        strings = [
//            "lastusedaccountid",
//            "lastusedcategoryid",
//            "lastusedtransferaccountid",
//            "lastusedprojectid",
//            "quickinputaccountid"
//        ]
//    )
//    fun shouldRemoveNotMappedIdInMigration12(optionName: String) {
//        val guid = Uuid.new().asString()
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, guid)
//            )
//            execSQL(
//                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
//                arrayOf(1, "Main", 0, 1, 1, 0, guid)
//            )
//            execSQL(
//                "INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (?,?,?,?)",
//                arrayOf(1, "Category", 1, guid)
//            )
//            execSQL(
//                "INSERT INTO Project (ProjectID, Name, SyncId) VALUES (?,?,?)",
//                arrayOf(1, "Project", guid)
//            )
//            // Creating options
//            execSQL(
//                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '100', '${
//                    Uuid.new().asString()
//                }')"
//            )
//            close()
//        }
//
//        var optionExists: Boolean
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            optionExists =
//                query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
//                    it.moveToNext()
//                }
//            close()
//        }
//
//        Assertions.assertFalse(optionExists)
//    }
//
//    @Test
//    @DisplayName("Should fill random transaction links in schedule history (ParentScheduledTransactionID) for removed parents")
//    fun shouldFillParentScheduledTransactionIDForMissingScheduleHistoryParentInMigration12() {
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, Uuid.new().asString())
//            )
//            execSQL(
//                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
//                arrayOf(1, "Main", 0, 1, 1, 0, Uuid.new().asString())
//            )
//            // Creating History
//            execSQL(
//                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
//                arrayOf(
//                    1,
//                    1,
//                    666,
//                    "2014-01-30 17:25:05",
//                    1,
//                    1000.0,
//                    1,
//                    1,
//                    "2014-01-30 17:25:05",
//                    1,
//                    false,
//                    false,
//                    Uuid.new().asString()
//                )
//            )
//            close()
//        }
//
//        var parentId: String? = null
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            query("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
//                if (it.moveToNext())
//                    parentId = it.getString(0)
//            }
//            close()
//        }
//
//        Assertions.assertNotNull(parentId, "not null")
//        Assertions.assertNotEquals("", parentId, "not empty string")
//        Assertions.assertNotEquals(emptyGuid().asString(), parentId, "not empty guid")
//    }
//
//    @Test
//    @DisplayName("Should keep transaction links in schedule history (ParentScheduledTransactionID) for removed parents")
//    fun shouldKeepTheSameIdForSameMissingParentScheduledTransactionIDInMigration12() {
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating currency and accounts
//            execSQL(
//                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
//                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, Uuid.new().asString())
//            )
//            execSQL(
//                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
//                arrayOf(1, "Main", 0, 1, 1, 0, Uuid.new().asString())
//            )
//            // Creating History
//            execSQL(
//                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
//                arrayOf(
//                    1,
//                    1,
//                    666,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    1000.0,
//                    1,
//                    1,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    false,
//                    false,
//                    Uuid.new().asString()
//                )
//            )
//            execSQL(
//                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
//                arrayOf(
//                    2,
//                    1,
//                    666,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    1000.0,
//                    1,
//                    1,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    false,
//                    false,
//                    Uuid.new().asString()
//                )
//            )
//            execSQL(
//                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
//                arrayOf(
//                    3,
//                    1,
//                    667,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    1000.0,
//                    1,
//                    1,
//                    DateTypeConverter.toString(currentLocalDateTime()),
//                    1,
//                    false,
//                    false,
//                    Uuid.new().asString()
//                )
//            )
//            close()
//        }
//
//        val ids = ArrayList<String>()
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            query("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
//                while (it.moveToNext())
//                    ids.add(it.getString(0))
//            }
//            close()
//        }
//
//        Assertions.assertEquals(3, ids.size)
//        Assertions.assertEquals(ids[0], ids[1], "Items with same parents must have the same UUIDs")
//        Assertions.assertNotEquals(
//            ids[1],
//            ids[2],
//            "Items with different parents must have the different UUIDs"
//        )
//    }
//
//    @Test
//    @DisplayName("Should keep records for missing accounts (AccountAccountID)")
//    fun shouldKeepRecordsWithNotMappedAccountInMigration12() {
//        helper.createDatabase(TEST_DB, 11).apply {
//            // Creating History
//            execSQL(
//                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
//                arrayOf(
//                    1,
//                    1,
//                    666,
//                    "2014-01-30 17:25:05",
//                    1,
//                    1000.0,
//                    1,
//                    1,
//                    "2014-01-30 17:25:05",
//                    1,
//                    false,
//                    false,
//                    Uuid.new().asString()
//                )
//            )
//            close()
//        }
//
//        var accountId: String? = null
//        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
//            query("SELECT AccountAccountID FROM HistoryScheduledTransaction").use {
//                if (it.moveToNext())
//                    accountId = it.getString(0)
//            }
//            close()
//        }
//
//        Assertions.assertNotNull(accountId, "not null")
//        Assertions.assertNotEquals("", accountId, "not empty string")
//        Assertions.assertNotEquals(emptyGuid().asString(), accountId, "not empty guid")
//    }

    companion object {
        private val tempDir = Files.createTempDirectory("migration-test").toFile()

        @JvmStatic
        @AfterClass
        fun suiteTearDown() {
            tempDir.deleteRecursively()
        }

        // Gradle runs tests with the module directory as working dir
        private const val SCHEMAS_DIR = "../database/schemas"
        private const val FIXTURES_DIR = "src/desktopTest/databases"

        // User data that must survive a migration
        private val DATA_TABLES = listOf(
            "Account", "Category", "Currency", "Project", "Receiver",
            "Transaction", "Split", "ScheduledTransaction", "Budget"
        )
    }
}
