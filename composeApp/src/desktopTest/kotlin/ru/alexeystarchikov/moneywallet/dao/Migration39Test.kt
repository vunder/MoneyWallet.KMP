package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.orchestrators.LocalOrchestrator
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.helpers.fillSyncSetup
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class Migration39Test : MigrationTestBase() {
    private val shopId = Uuid.random().toHexString()
    private val transactionId = Uuid.random().toHexString()

    /** v38 database as it is on a device: schema, FTS tables with triggers (Migration34) and the old delete trigger */
    private suspend fun createVersion38() {
        helper.createDatabase(33).close()
        helper.runMigrationsAndValidate(38, migrations).apply {
            execSQL(
                "CREATE TRIGGER delete_receiver BEFORE DELETE ON Receiver FOR EACH ROW BEGIN " +
                    "UPDATE `Transaction` SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID; END"
            )
            execSQL("INSERT INTO Currency (CurrencyID, Name, ISOCode, IsPrefix, Digits, IsMain) VALUES(x'01', 'Ruble', 'RUB', 0, 2, 1)")
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) VALUES(x'02', 'Wallet', 0, x'01', 1, 1)")
            execSQL("INSERT INTO Receiver (ReceiverID, Name, Description) VALUES(x'$shopId', 'Shop', 'Nearby')")
            execSQL(
                "INSERT INTO `Transaction` (TransactionID, Date, Amount, AccountAccountID, ReceiverReceiverID, IsConfirmed) " +
                    "VALUES(x'$transactionId', '2026-01-01 10:00:00', -1, x'02', x'$shopId', 1)"
            )
            close()
        }
    }

    private fun SQLiteConnection.text(sql: String): String? =
        prepare(sql).use { if (it.step() && !it.isNull(0)) it.getText(0) else null }

    private fun SQLiteConnection.objects(where: String): Map<String, String> = buildMap {
        prepare("SELECT name, sql FROM sqlite_master WHERE sql IS NOT NULL AND ($where)").use {
            while (it.step())
                put(it.getText(0), it.getText(1).replace("`", "").replace(Regex("\\s+"), " ").trim())
        }
    }

    private fun SQLiteConnection.receiverColumns(): Set<String> = buildSet {
        prepare("SELECT name || ' ' || type || ' ' || \"notnull\" || ' ' || pk FROM pragma_table_info('Receiver')").use {
            while (it.step()) add(it.getText(0))
        }
    }

    @Test
    fun existingReceiversBecomeRootsWithFullNameEqualToName() = runTest {
        createVersion38()

        helper.runMigrationsAndValidate(39, migrations).use {
            assertEquals("Shop", it.text("SELECT FullName FROM Receiver"))
            assertEquals("Nearby", it.text("SELECT Description FROM Receiver"))
            assertEquals(1, it.query("SELECT COUNT(*) FROM Receiver WHERE ParentReceiverReceiverID IS NULL"))
            assertEquals(1, it.query("SELECT COUNT(*) FROM ReceiverFts WHERE ReceiverFts MATCH 'Shop'"))
            assertEquals(1, it.query("SELECT COUNT(*) FROM TransactionFts WHERE TransactionFts MATCH 'Shop'"))
        }
    }

    @Test
    fun migratedDatabaseHasSameReceiverObjectsAsFreshOne() = runTest {
        createVersion38()
        val freshFile = File(tempDir, "fresh.sqlite")
        listOf("", "-wal", "-shm").forEach { File(freshFile.path + it).delete() }
        val fresh = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(Room.databaseBuilder<MoneyWalletDatabaseInternal>(freshFile.path))
        )
        fresh.receiverDao.all()
        fresh.close()

        helper.runMigrationsAndValidate(39, migrations).use { migrated ->
            BundledSQLiteDriver().open(freshFile.path).use { expected ->
                assertEquals(expected.receiverColumns(), migrated.receiverColumns())
                // Other delete_* triggers are not touched by the migration
                listOf(
                    "type='trigger' AND (name='delete_receiver' OR name NOT LIKE 'delete_%')",
                    "type='index' AND tbl_name='Receiver'",
                    "name IN ('ReceiverFts', 'TransactionFts')"
                ).forEach {
                    val objects = expected.objects(it)
                    assertTrue(objects.isNotEmpty(), it)
                    assertEquals(objects, migrated.objects(it))
                }
            }
        }
    }

    /** Columns may already exist, e.g. after an interrupted or repeated migration */
    @Test
    fun migrationSkipsColumnsThatAlreadyExist() = runTest {
        createVersion38()
        BundledSQLiteDriver().open(File(tempDir, "migration-test.sqlite").path).use {
            it.execSQL("ALTER TABLE `Receiver` ADD COLUMN `FullName` TEXT")
            it.execSQL("ALTER TABLE `Receiver` ADD COLUMN `ParentReceiverReceiverID` BLOB")
            it.execSQL("UPDATE Receiver SET FullName = 'Mall:Shop'")
        }

        helper.runMigrationsAndValidate(39, migrations).use {
            assertEquals("Mall:Shop", it.text("SELECT FullName FROM Receiver"))
            assertEquals(1, it.query("SELECT COUNT(*) FROM ReceiverFts WHERE ReceiverFts MATCH 'Shop'"))
        }
    }

    /** The sync library lists columns in its update trigger and never recreates an existing one */
    @Test
    fun syncTracksNewColumnsButNotThePrefill() = runTest {
        createVersion38()
        BundledSQLiteDriver().open(File(tempDir, "migration-test.sqlite").path).use {
            val orchestrator = LocalOrchestrator(SqliteSyncProvider(it), SyncOptions(), it.fillSyncSetup())
            orchestrator.provision(
                orchestrator.getSchema(),
                mutableSetOf(SyncProvision.TrackingTable, SyncProvision.Triggers),
                progress = null
            )
        }

        helper.runMigrationsAndValidate(39, migrations).use {
            fun isTracked(update: String): Boolean {
                it.execSQL("DELETE FROM Receiver_tracking")
                it.execSQL("UPDATE Receiver SET $update")
                return it.query("SELECT COUNT(*) FROM Receiver_tracking") == 1L
            }
            assertEquals(0, it.query("SELECT COUNT(*) FROM Receiver_tracking"))
            assertTrue(isTracked("ParentReceiverReceiverID=x'03'"))
            assertTrue(isTracked("FullName='Mall:Shop'"))
            assertTrue(isTracked("Name='Store'"))
            assertFalse(isTracked("Name='Store'"))

            val synced = it.fillSyncSetup().tables.single { table -> table.tableName == "Receiver" }.columns.toList()
            assertTrue(synced.containsAll(listOf("FullName", "ParentReceiverReceiverID")))
        }
    }

    /** Budget sync trigger was provisioned before Migration36 added PeriodStart/PeriodEnd (#168) */
    @Test
    fun syncTracksBudgetPeriodColumnsAddedAfterProvisioning() = runTest {
        helper.createDatabase(33).close()
        helper.runMigrationsAndValidate(35, migrations).use {
            val orchestrator = LocalOrchestrator(SqliteSyncProvider(it), SyncOptions(), it.fillSyncSetup())
            orchestrator.provision(
                orchestrator.getSchema(),
                mutableSetOf(SyncProvision.TrackingTable, SyncProvision.Triggers),
                progress = null
            )
            it.execSQL("INSERT INTO Budget (BudgetID, Name, Type, AmountLimit) VALUES(x'05', 'Food', 0, 100)")
        }

        helper.runMigrationsAndValidate(39, migrations).use {
            fun isTracked(update: String): Boolean {
                it.execSQL("DELETE FROM Budget_tracking")
                it.execSQL("UPDATE Budget SET $update")
                return it.query("SELECT COUNT(*) FROM Budget_tracking") == 1L
            }
            assertTrue(isTracked("PeriodStart='2026-01-01'"))
            assertTrue(isTracked("PeriodEnd='2026-01-31'"))
            assertTrue(isTracked("Name='Groceries'"))
            assertFalse(isTracked("Name='Groceries'"))
        }
    }
}
