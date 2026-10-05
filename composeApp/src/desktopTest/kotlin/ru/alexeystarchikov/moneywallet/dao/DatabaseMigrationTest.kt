package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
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
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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
                helper.runMigrationsAndValidate(DB_VERSION, migrations).close()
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
    private val migrations = ALL_MIGRATIONS.toList()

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
    @Test
    fun `uuidOrderInMigration12 - Should keep items order when migrating list of ids`() = runTest {
        listOf("accountsorder", "accountsontile").forEach { optionName ->
            testTearDown()
            helper.createDatabase(11).apply {
                // Creating currency and accounts
                execSQL(
                    """
                    INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                    VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                        Uuid.random().toString().uppercase()
                    }')
                    """
                )
                (1..6).forEach {
                    val guid = "$it" + Uuid.NIL.toString().uppercase().substring(1)
                    execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
                }
                // Creating options
                execSQL(
                    "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
                        Uuid.random().toString().uppercase()
                    }')"
                )
                close()
            }

            var ids: List<ByteArray>
            val accounts = hashMapOf<String, ByteArray>()
            helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                prepare("SELECT AccountID, Name FROM Account").use {
                    while (it.step())
                        accounts[it.getText(1)] = it.getBlob(0)
                }
                val order =
                    prepare("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                        it.step()
                        it.getText(0)
                    }
                ids = order.split(",".toRegex()).map { Uuid.parse(it).toByteArray() }
                close()
            }

            assertEquals(6, ids.size, "Should migrate all accounts")
            assertContentEquals(accounts["Main1"], ids[3], "Account 1 should be in position 4")
            assertContentEquals(accounts["Main2"], ids[1], "Account 2 should be in position 2")
            assertContentEquals(accounts["Main3"], ids[0], "Account 3 should be in position 1")
            assertContentEquals(accounts["Main4"], ids[4], "Account 4 should be in position 5")
            assertContentEquals(accounts["Main5"], ids[5], "Account 5 should be in position 6")
            assertContentEquals(accounts["Main6"], ids[2], "Account 6 should be in position 3")
        }
    }

    @Test
    fun `shouldSkipNullIdsInMigration12 - Should skip null uuid when migrating list of ids`() =
        runTest {
            listOf("accountsorder", "accountsontile").forEach { optionName ->
                testTearDown()
                helper.createDatabase(11).apply {
                    // Creating currency and accounts
                    execSQL(
                        """
                        INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                        VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                            Uuid.random().toString().uppercase()
                        }')
                        """
                    )
                    (1..3).forEach {
                        val guid = "$it" + Uuid.NIL.toString().uppercase().substring(1)
                        execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
                    }
                    // Creating options
                    execSQL(
                        "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
                            Uuid.random().toString().uppercase()
                        }')"
                    )
                    close()
                }

                var ids: List<String>
                val accounts = hashMapOf<String, String>()
                helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                    prepare("SELECT AccountID, Name FROM Account").use {
                        while (it.step())
                            accounts[it.getText(1)] = it.getText(0)
                    }
                    val order =
                        prepare("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                            it.step()
                            it.getText(0)
                        }
                    ids = order.split(",".toRegex())
                    close()
                }

                assertEquals(3, ids.size, "Skip uuids for not existing accounts")
            }
        }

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

    @Test
    fun `shouldMigrateIdInMigration12 - Should migrate id in options`() = runTest {
        listOf(
            "lastusedaccountid",
            "lastusedcategoryid",
            "lastusedtransferaccountid",
            "lastusedprojectid",
            "quickinputaccountid"
        ).forEach { optionName ->
            testTearDown()
            val guid = Uuid.random().toString().uppercase()
            helper.createDatabase(11).apply {
                // Creating currency and accounts
                execSQL(
                    """
                    INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                    VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                        Uuid.random().toString().uppercase()
                    }')
                    """
                )
                execSQL(
                    """
                    INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId)
                    VALUES (1, 'Main', 0, 1, 1, 0, '$guid')
                    """
                )
                execSQL("INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (1, 'Category', 1, '$guid')")
                execSQL("INSERT INTO Project (ProjectID, Name, SyncId) VALUES (1, 'Project', '$guid')")
                // Creating options
                execSQL(
                    "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '1', '${
                        Uuid.random().toString().uppercase()
                    }')"
                )
                close()
            }

            var optionValue: String
            helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                optionValue =
                    prepare("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                        it.step()
                        it.getText(0)
                    }
                close()
            }

            assertEquals(guid, optionValue)
        }
    }

    @Test
    fun `shouldRemoveNotMappedIdInMigration12 - Should remove option when id not mapped`() =
        runTest {
            listOf(
                "lastusedaccountid",
                "lastusedcategoryid",
                "lastusedtransferaccountid",
                "lastusedprojectid",
                "quickinputaccountid"
            ).forEach { optionName ->
                testTearDown()
                val guid = Uuid.random().toString().uppercase()
                helper.createDatabase(11).apply {
                    // Creating currency and accounts
                    execSQL(
                        """
                    INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                    VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                            Uuid.random().toString().uppercase()
                        }')
                    """
                    )
                    execSQL(
                        """
                    INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId)
                    VALUES (1, 'Main', 0, 1, 1, 0, '$guid')
                    """
                    )
                    execSQL("INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (1, 'Category', 1, '$guid')")
                    execSQL("INSERT INTO Project (ProjectID, Name, SyncId) VALUES (1, 'Project', '$guid')")
                    // Creating options
                    execSQL(
                        "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '100', '${
                            Uuid.random().toString().uppercase()
                        }')"
                    )
                    close()
                }

                var optionExists: Boolean
                helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                    optionExists =
                        prepare("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                            it.step()
                        }
                    close()
                }

                assertFalse(optionExists)
            }
        }

    @Test
    fun `shouldFillParentScheduledTransactionIDForMissingScheduleHistoryParentInMigration12 - Should fill random transaction links in schedule history (ParentScheduledTransactionID) for removed parents`() =
        runTest {
            helper.createDatabase(11).apply {
                // Creating currency and accounts
                execSQL(
                    """
                    INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                    VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                        Uuid.random().toString().uppercase()
                    }')
                    """
                )
                execSQL(
                    """
                    INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId)
                    VALUES (1, 'Main', 0, 1, 1, 0, '${Uuid.random().toString().uppercase()}')
                    """
                )
                // Creating History
                execSQL(
                    """INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId)
                    VALUES (
                    1,
                    1,
                    666,
                    '2014-01-30 17:25:05',
                    1,
                    1000.0,
                    1,
                    1,
                    '2014-01-30 17:25:05',
                    1,
                    false,
                    false,
                    '${Uuid.random().toString().uppercase()}'
                )
                """
                )
                close()
            }

            var parentId: ByteArray? = null
            helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                prepare("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
                    if (it.step())
                        parentId = it.getBlob(0)
                }
                close()
            }

            assertNotNull(parentId, "not null")
            assertFalse(parentId.isEmpty(), "not empty string")
            assertFalse(Uuid.NIL.toByteArray().contentEquals(parentId), "not empty guid")
        }

    @Test
    fun `shouldKeepTheSameIdForSameMissingParentScheduledTransactionIDInMigration12 - Should keep transaction links in schedule history (ParentScheduledTransactionID) for removed parents`() =
        runTest {
            helper.createDatabase(11).apply {
                // Creating currency and accounts
                execSQL(
                    """
                    INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId)
                    VALUES(1, 'US Dollar', 'USD', '$', 1, 2, 1, '${
                        Uuid.random().toString().uppercase()
                    }')
                    """
                )
                execSQL(
                    """
                    INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId)
                    VALUES (1, 'Main', 0, 1, 1, 0, '${Uuid.random().toString().uppercase()}')
                    """
                )
                // Creating History
                execSQL(
                    """INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId)
                        VALUES (
                        1,
                        1,
                        666,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        1000.0,
                        1,
                        1,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        false,
                        false,
                        '${Uuid.random().toString().uppercase()}'
                    )
                    """
                )
                execSQL(
                    """INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId)
                        VALUES (
                        2,
                        1,
                        666,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        1000.0,
                        1,
                        1,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        false,
                        false,
                        '${Uuid.random().toString().uppercase()}'
                    )
                    """
                )
                execSQL(
                    """INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId)
                        VALUES (
                        3,
                        1,
                        667,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        1000.0,
                        1,
                        1,
                        '${DateTypeConverter.toString(currentLocalDateTime())}',
                        1,
                        false,
                        false,
                        '${Uuid.random().toString().uppercase()}'
                    )
                    """
                )
                close()
            }

            val ids = ArrayList<ByteArray>()
            helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                prepare("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
                    while (it.step())
                        ids.add(it.getBlob(0))
                }
                close()
            }

            assertEquals(3, ids.size)
            assertContentEquals(
                ids[0],
                ids[1],
                "Items with same parents must have the same UUIDs"
            )
            assertFalse(
                ids[1].contentEquals(ids[2]),
                "Items with different parents must have the different UUIDs"
            )
        }

    @Test
    fun `shouldKeepRecordsWithNotMappedAccountInMigration12 - Should keep records for missing accounts (AccountAccountID)`() =
        runTest {
            helper.createDatabase(11).apply {
                // Creating History
                execSQL(
                    """INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId)
                        VALUES (
                        1,
                        1,
                        666,
                        '2014-01-30 17:25:05',
                        1,
                        1000.0,
                        1,
                        1,
                        '2014-01-30 17:25:05',
                        1,
                        false,
                        false,
                        '${Uuid.random().toString().uppercase()}'
                    )
                    """
                )
                close()
            }

            var accountId: ByteArray? = null
            helper.runMigrationsAndValidate(DB_VERSION, migrations).apply {
                prepare("SELECT AccountAccountID FROM HistoryScheduledTransaction").use {
                    if (it.step())
                        accountId = it.getBlob(0)
                }
                close()
            }

            assertNotNull(accountId, "not null")
            assertFalse(accountId.isEmpty(), "not empty string")
            assertFalse(Uuid.NIL.toByteArray().contentEquals(accountId), "not empty guid")
        }

    /** Migration34 must rebuild FTS tables (dropping duplicated rows) and restore their triggers. */
    @Test
    fun migration34RecreatesFtsTables() = runTest {
        val currencyId = Uuid.random().toString()
        helper.createDatabase(33).apply {
            // FTS state of a v33 database (created outside Room schema)
            execSQL("CREATE VIRTUAL TABLE AccountFts USING fts5(id, Name, tokenize='unicode61 remove_diacritics 2')")
            execSQL("CREATE TRIGGER account_fts_insert AFTER INSERT ON Account BEGIN INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            execSQL("INSERT INTO Currency (CurrencyID, Name, ISOCode, IsPrefix, Digits, IsMain) VALUES('$currencyId', 'Ruble', 'RUB', 0, 2, 1)")
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) VALUES('${Uuid.random()}', 'Wallet', 0, '$currencyId', 1, 1)")
            // Duplicated FTS row (trigger already added one), as left by a broken earlier update
            execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
            assertEquals(2, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Wallet'"))
            close()
        }

        helper.runMigrationsAndValidate(34, migrations).apply {
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Wallet'"))
            // Triggers must keep the index in sync after migration
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) SELECT randomblob(16), 'Card', 0, CurrencyID, 1, 1 FROM Currency")
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Card'"))
            close()
        }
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
            .filter { f -> BundledSQLiteDriver().open(f.path).use { it.hasColumn("Transaction", "SyncId") } }
        assertTrue(fixtures.isNotEmpty(), "No fixtures with SyncId")

        val failures = fixtures.flatMap { fixture ->
            val db = File(tempDir, "values-${fixture.name}").also { fixture.copyTo(it) }
            val before = BEFORE_QUERIES.mapValues { (_, sql) -> db.rows(sql) }
            val logger = RecordingCrashLogger()
            val error = DatabaseHelper.checkDatabase(
                Path(db.path),
                { Room.databaseBuilder<MoneyWalletDatabaseInternal>(db.path) },
                logger
            )
            if (!error.hasNoError()) return@flatMap listOf("${fixture.name}: $error ${logger.errors}")

            before.flatMap { (table, rowsBefore) ->
                val rowsAfter = db.rows(AFTER_QUERIES.getValue(table))
                // Rows with a NIL SyncId get a fresh id in Migration12, so they can't be matched by id
                val missing = rowsBefore.keys - rowsAfter.keys - NIL_ID
                val changed = rowsBefore.filter { (id, row) ->
                    val after = rowsAfter[id] ?: return@filter false
                    // Migration12 fills orphan links (null) with a generated uuid
                    row.size != after.size || row.indices.any { i -> row[i] != after[i] && !(row[i] == null && after[i] != null && i in LINK_COLUMNS.getValue(table)) }
                }
                buildList {
                    if (missing.isNotEmpty()) add("${fixture.name} $table: ${missing.size}/${rowsBefore.size} rows missing, e.g. ${missing.first()}")
                    if (changed.isNotEmpty()) add(
                        "${fixture.name} $table: ${changed.size}/${rowsBefore.size} rows changed, e.g. " +
                            changed.entries.take(2).joinToString { (id, row) -> "$id $row -> ${rowsAfter[id]}" }
                    )
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    /** First column is the row key, the rest are the compared values (all read as text). */
    private fun File.rows(sql: String): Map<String, List<String?>> =
        BundledSQLiteDriver().open(path).use { c ->
            c.prepare(sql).use { st ->
                buildMap {
                    while (st.step()) {
                        val values = (0 until st.getColumnCount()).map { if (st.isNull(it)) null else st.getText(it) }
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
            "Transaction" to "SELECT ${uuid("t.SyncId")}, t.Date, t.Amount, t.Memo, ${uuid("a.SyncId")}, ${uuid("c.SyncId")} FROM `Transaction` t LEFT JOIN Account a ON a.AccountID = t.AccountAccountID LEFT JOIN Category c ON c.CategoryID = t.CategoryCategoryID",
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
