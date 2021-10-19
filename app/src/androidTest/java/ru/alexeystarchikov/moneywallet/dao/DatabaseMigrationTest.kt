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
    fun migrateToLatest() {
        val files = InstrumentationRegistry.getInstrumentation().context.assets.list("databases")
        files?.forEach {
            testDatabaseToLatestVersion("databases/$it")

            InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(TEST_DB)
        }
    }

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

        Assert.assertTrue(assetName, error.hasNoError())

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
