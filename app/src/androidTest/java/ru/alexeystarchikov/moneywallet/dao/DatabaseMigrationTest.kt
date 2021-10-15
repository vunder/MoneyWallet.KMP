package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.FileOutputStream
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MoneyWalletDatabaseInternal::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @After
    fun cleanup() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(TEST_DB)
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
        helper.createDatabase(TEST_DB, 1).apply {
            close()
        }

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
    fun migrate_2_20_3_to_latest() =
        testDatabaseToLatestVersion("databases/2_20_3_2020-08-01-21-04-52-auto_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_27_10_to_latest() =
        testDatabaseToLatestVersion("databases/2_27_10_2020-10-01-10-33-35_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_27_10_to_latest_2() =
        testDatabaseToLatestVersion("databases/2_27_10_2020-12-27-08-42-15-auto_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_27_10_to_latest_3() =
        testDatabaseToLatestVersion("databases/2_27_10_2021-01-31-18-38-46-auto_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_27_10_to_latest_4() =
        testDatabaseToLatestVersion("databases/2_27_10_2021-04-01-14-33-09-auto_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_28_11_to_latest() =
        testDatabaseToLatestVersion("databases/2_28_11_2021-08-23-06-05-57_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_28_11_to_latest_2() =
        testDatabaseToLatestVersion("databases/2_28_11_2021-09-01-19-15-38_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_2_28_11_to_latest_3() =
        testDatabaseToLatestVersion("databases/2_28_11_2021-10-08-17-35-27_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_3_0_12_to_latest() =
        testDatabaseToLatestVersion("databases/3_0_12_2021-10-14-14-49-03_decrypted.sqlite")

    @Test
    @Throws(IOException::class)
    fun migrate_3_1_13_to_latest() =
        testDatabaseToLatestVersion("databases/3_1_13_2021-10-15-20-19-45-auto_decrypted.sqlite")

    private fun testDatabaseToLatestVersion(assetName: String) {
        // Making database copy
        val inputStream = InstrumentationRegistry.getInstrumentation().context.assets.open(
            assetName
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

        Assert.assertTrue(error.hasNoError())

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
}
