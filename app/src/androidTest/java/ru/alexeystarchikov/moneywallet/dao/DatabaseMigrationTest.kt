package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.jupiter.api.*
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.io.FileOutputStream
import java.io.IOException
import java.util.*
import java.util.stream.Stream

class DatabaseMigrationTest {
    private val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MoneyWalletDatabaseInternal::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @AfterEach
    fun cleanup() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(TEST_DB)
    }

    @ParameterizedTest
    @MethodSource("assets")
    fun migrateToLatest(assetName: String) {
        // Making database copy
        val inputStream = InstrumentationRegistry.getInstrumentation().context.assets.open(
            "databases/$assetName"
        )
        val dbFile =
            InstrumentationRegistry.getInstrumentation().targetContext.getDatabasePath(TEST_DB)
        FileOutputStream(dbFile).use { outputStream ->
            val buffer = ByteArray(10_000)
            var read: Int
            while (inputStream.read(buffer).also { read = it } > 0) {
                outputStream.write(buffer, 0, read)
            }
            outputStream.close()
        }

        // Performing test
        val error = DatabaseHelper.checkDatabase(
            InstrumentationRegistry.getInstrumentation().targetContext,
            TEST_DB
        )

        Assertions.assertTrue(error.hasNoError(), "$error: $assetName")

        // Opening database to check integrity
        Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MoneyWalletDatabaseInternal::class.java,
            TEST_DB
        )
            .addMigrations(*ALL_MIGRATIONS)
            .build().apply {
                openHelper.writableDatabase
                close()
            }
    }

    @Test
    @Throws(IOException::class)
    fun migrate1ToLatest() {
        helper.createDatabase(TEST_DB, 1).apply {
            // db has schema version 1. insert some data using SQL queries.
            // You cannot use DAO classes because they expect the latest schema.
            execSQL("select * from Account")
            query("insert into Option (Name, Value) VALUES('foo', 'boo')")
            // Prepare for the next version.
            close()
        }

        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            close()
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To5() {
        helper.createDatabase(TEST_DB, 2).apply {
            close()
        }

        helper.runMigrationsAndValidate(TEST_DB, 5, true, *ALL_MIGRATIONS).apply {
            close()
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["accountsorder", "accountsontile"])
    @DisplayName("Should keep items order when migrating list of ids")
    fun uuidOrderInMigration12(optionName: String) {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, UUID.randomUUID().asString())
            )
            (1..6).forEach {
                val guid = "$it" + emptyGuid().asString().substring(1)
                execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
            }
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
                    UUID.randomUUID().asString()
                }')"
            )
            close()
        }

        var ids: List<String>
        val accounts = hashMapOf<String, String>()
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT AccountID, Name FROM Account").use {
                while (it.moveToNext())
                    accounts[it.getString(1)] = it.getString(0)
            }
            val order = query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                it.moveToNext()
                it.getString(0)
            }
            ids = order.split(",".toRegex())
            close()
        }

        Assertions.assertEquals(6, ids.size, "Should migrate all accounts")
        Assertions.assertEquals(accounts["Main1"], ids[3], "Account 1 should be in position 4")
        Assertions.assertEquals(accounts["Main2"], ids[1], "Account 2 should be in position 2")
        Assertions.assertEquals(accounts["Main3"], ids[0], "Account 3 should be in position 1")
        Assertions.assertEquals(accounts["Main4"], ids[4], "Account 4 should be in position 5")
        Assertions.assertEquals(accounts["Main5"], ids[5], "Account 5 should be in position 6")
        Assertions.assertEquals(accounts["Main6"], ids[2], "Account 6 should be in position 3")
    }

    @ParameterizedTest
    @ValueSource(strings = ["accountsorder", "accountsontile"])
    @DisplayName("Should skip null uuid when migrating list of ids")
    fun shouldSkipNullIdsInMigration12(optionName: String) {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, UUID.randomUUID().asString())
            )
            (1..3).forEach {
                val guid = "$it" + emptyGuid().asString().substring(1)
                execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES ($it, 'Main$it', 0, 1, 1, 1, '$guid')")
            }
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '0=3&1=2&2=6&3=1&4=4&5=5', '${
                    UUID.randomUUID().asString()
                }')"
            )
            close()
        }

        var ids: List<String>
        val accounts = hashMapOf<String, String>()
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT AccountID, Name FROM Account").use {
                while (it.moveToNext())
                    accounts[it.getString(1)] = it.getString(0)
            }
            val order = query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                it.moveToNext()
                it.getString(0)
            }
            ids = order.split(",".toRegex())
            close()
        }

        Assertions.assertEquals(3, ids.size, "Skip uuids for not existing accounts")
    }

    @Test
    @DisplayName("Should migrate uuid for groupsviewastiles")
    fun uuidsForGroupViewInMigration12() {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            (1..6).forEach {
                val guid = "$it" + emptyGuid().asString().substring(1)
                execSQL("INSERT INTO AccountsGroup (AccountsGroupID, Name, SyncId) VALUES ($it, 'Group$it', '$guid')")
            }
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.groupsviewastiles', '3=0&1=0&4=1&2=1&5=0&6=0', '${
                    UUID.randomUUID().asString()
                }')"
            )
            close()
        }

        var ids: List<List<String>>
        val accounts = hashMapOf<String, String>()
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT AccountsGroupID, Name FROM AccountsGroup").use {
                while (it.moveToNext())
                    accounts[it.getString(1)] = it.getString(0)
            }
            val order =
                query("SELECT Value FROM Option WHERE Name='application.groupsviewastiles'").use {
                    it.moveToNext()
                    it.getString(0)
                }
            ids = order.split("&".toRegex()).map { it.split("=".toRegex()) }
            close()
        }

        Assertions.assertEquals(6, ids.size, "Should migrate all groups")
        ids.forEach {
            Assertions.assertTrue(
                accounts.containsValue(it[0]),
                "Should migrate for group ${it[0]} (item ${ids.indexOf(it)})"
            )
        }
    }

    @ParameterizedTest
    @DisplayName("Should migrate id in options")
    @CsvSource(
        value = [
            "lastusedaccountid,Account",
            "lastusedcategoryid,Category",
            "lastusedtransferaccountid,Account",
            "lastusedprojectid,Project",
            "quickinputaccountid,Account"
        ]
    )
    fun shouldMigrateIdInMigration12(optionName: String, tableName: String) {
        val guid = UUID.randomUUID().asString()
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, guid)
            )
            execSQL(
                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
                arrayOf(1, "Main", 0, 1, 1, 0, guid)
            )
            execSQL(
                "INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (?,?,?,?)",
                arrayOf(1, "Category", 1, guid)
            )
            execSQL(
                "INSERT INTO Project (ProjectID, Name, SyncId) VALUES (?,?,?)",
                arrayOf(1, "Project", guid)
            )
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '1', '${
                    UUID.randomUUID().asString()
                }')"
            )
            close()
        }

        var optionValue: String
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            optionValue =
                query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                    it.moveToNext()
                    it.getString(0)
                }
            close()
        }

        Assertions.assertEquals(guid, optionValue)
    }

    @ParameterizedTest
    @DisplayName("Should remove option when id not mapped")
    @CsvSource(
        value = [
            "lastusedaccountid,Account",
            "lastusedcategoryid,Category",
            "lastusedtransferaccountid,Account",
            "lastusedprojectid,Project",
            "quickinputaccountid,Account"
        ]
    )
    fun shouldRemoveNotMappedIdInMigration12(optionName: String, tableName: String) {
        val guid = UUID.randomUUID().asString()
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, guid)
            )
            execSQL(
                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
                arrayOf(1, "Main", 0, 1, 1, 0, guid)
            )
            execSQL(
                "INSERT INTO Category (CategoryID, Name, IsIncome, SyncId) VALUES (?,?,?,?)",
                arrayOf(1, "Category", 1, guid)
            )
            execSQL(
                "INSERT INTO Project (ProjectID, Name, SyncId) VALUES (?,?,?)",
                arrayOf(1, "Project", guid)
            )
            // Creating options
            execSQL(
                "INSERT INTO Option (OptionID, Name, Value, SyncId) VALUES (1, 'application.$optionName', '100', '${
                    UUID.randomUUID().asString()
                }')"
            )
            close()
        }

        var optionExists: Boolean
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            optionExists =
                query("SELECT Value FROM Option WHERE Name='application.$optionName'").use {
                    it.moveToNext()
                }
            close()
        }

        Assertions.assertFalse(optionExists)
    }

    @Test
    @DisplayName("Should keep transaction links in schedule history (ParentScheduledTransactionID) for removed parents")
    fun shouldFillParentScheduledTransactionIDForMissingScheduleHistoryParentInMigration12() {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, UUID.randomUUID().asString())
            )
            execSQL(
                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
                arrayOf(1, "Main", 0, 1, 1, 0, UUID.randomUUID().asString())
            )
            // Creating History
            execSQL(
                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf(
                    1,
                    1,
                    666,
                    "2014-01-30 17:25:05",
                    1,
                    1000.0,
                    1,
                    1,
                    "2014-01-30 17:25:05",
                    1,
                    false,
                    false,
                    UUID.randomUUID().asString()
                )
            )
            close()
        }

        var parentId: String? = null
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
                if (it.moveToNext())
                    parentId = it.getString(0)
            }
            close()
        }

        Assertions.assertNotNull(parentId, "not null")
        Assertions.assertNotEquals("", parentId, "not empty string")
        Assertions.assertNotEquals(emptyGuid().asString(), parentId, "not empty guid")
    }

    @Test
    @DisplayName("Should keep transaction links in schedule history (ParentScheduledTransactionID) for removed parents")
    fun shouldKeepTheSameIdForSameMissingParentScheduledTransactionIDInMigration12() {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating currency and accounts
            execSQL(
                "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES(?,?,?,?,?,?,?,?)",
                arrayOf(1, "US Dollar", "USD", "$", 1, 2, 1, UUID.randomUUID().asString())
            )
            execSQL(
                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, SyncId) VALUES (?,?,?,?,?,?,?)",
                arrayOf(1, "Main", 0, 1, 1, 0, UUID.randomUUID().asString())
            )
            // Creating History
            execSQL(
                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf(
                    1,
                    1,
                    666,
                    DateTypeConverter.toString(Date()),
                    1,
                    1000.0,
                    1,
                    1,
                    DateTypeConverter.toString(Date()),
                    1,
                    false,
                    false,
                    UUID.randomUUID().asString()
                )
            )
            execSQL(
                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf(
                    2,
                    1,
                    666,
                    DateTypeConverter.toString(Date()),
                    1,
                    1000.0,
                    1,
                    1,
                    DateTypeConverter.toString(Date()),
                    1,
                    false,
                    false,
                    UUID.randomUUID().asString()
                )
            )
            execSQL(
                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf(
                    3,
                    1,
                    667,
                    DateTypeConverter.toString(Date()),
                    1,
                    1000.0,
                    1,
                    1,
                    DateTypeConverter.toString(Date()),
                    1,
                    false,
                    false,
                    UUID.randomUUID().asString()
                )
            )
            close()
        }

        val ids = ArrayList<String>()
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT ParentScheduledTransactionID FROM HistoryScheduledTransaction").use {
                while (it.moveToNext())
                    ids.add(it.getString(0))
            }
            close()
        }

        Assertions.assertEquals(3, ids.size)
        Assertions.assertEquals(ids[0], ids[1], "Items with same parents must have the same UUIDs")
        Assertions.assertNotEquals(ids[1], ids[2], "Items with different parents must have the different UUIDs")
    }

    @Test
    @DisplayName("Should keep records for missing accounts (AccountAccountID)")
    fun shouldKeepRecordsWithNotMappedAccountInMigration12() {
        helper.createDatabase(TEST_DB, 11).apply {
            // Creating History
            execSQL(
                "INSERT INTO HistoryScheduledTransaction (HistoryScheduleID, EditMode, ParentScheduledTransactionID, Date, AccountAccountID, Amount, IsConfirmed, Type, NextPayDate, PayedCount, WorkingDaysOnly, ExecuteAutomatically, SyncId) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf(
                    1,
                    1,
                    666,
                    "2014-01-30 17:25:05",
                    1,
                    1000.0,
                    1,
                    1,
                    "2014-01-30 17:25:05",
                    1,
                    false,
                    false,
                    UUID.randomUUID().asString()
                )
            )
            close()
        }

        var accountId: String? = null
        helper.runMigrationsAndValidate(TEST_DB, DB_VERSION, true, *ALL_MIGRATIONS).apply {
            query("SELECT AccountAccountID FROM HistoryScheduledTransaction").use {
                if (it.moveToNext())
                    accountId = it.getString(0)
            }
            close()
        }

        Assertions.assertNotNull(accountId, "not null")
        Assertions.assertNotEquals("", accountId, "not empty string")
        Assertions.assertNotEquals(emptyGuid().asString(), accountId, "not empty guid")
    }

    companion object {
        private const val TEST_DB = "migration-test.sqlite"

        @JvmStatic
        @Suppress("unused")
        fun assets(): Stream<String> {
            val assets = InstrumentationRegistry.getInstrumentation().context.assets
            val list = assets.list("databases")
            return Stream.of(*list)
        }
    }
}
