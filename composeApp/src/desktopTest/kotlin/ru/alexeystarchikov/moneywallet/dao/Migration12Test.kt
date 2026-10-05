package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter

class Migration12Test : MigrationTestBase() {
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
}
