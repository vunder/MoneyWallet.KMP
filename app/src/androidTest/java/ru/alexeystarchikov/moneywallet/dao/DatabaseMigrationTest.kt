package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.jupiter.api.*
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.FileOutputStream
import java.io.IOException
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

        Assertions.assertTrue(error.hasNoError(), assetName)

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

    companion object {
        private const val TEST_DB = "migration-test"

        @JvmStatic
        @Suppress("unused")
        fun assets(): Stream<String> {
            val assets = InstrumentationRegistry.getInstrumentation().context.assets
            val list = assets.list("databases")
            return Stream.of(*list)
        }
    }
}
