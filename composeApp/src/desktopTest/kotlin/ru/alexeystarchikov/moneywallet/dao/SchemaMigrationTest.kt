package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import java.nio.file.Paths
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class SchemaMigrationTest : MigrationTestBase() {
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
                helper.createDatabase(version).use { connection ->
                    if (version >= 34)
                        // Created outside of the Room schema, Migration35 refills it
                        connection.execSQL("CREATE VIRTUAL TABLE TransactionFts USING fts5(id, text)")
                }
                helper.runMigrationsAndValidate(DB_VERSION, migrations).close()
            }.exceptionOrNull()?.let { "$version -> $DB_VERSION: ${it.message}" }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun migrate1ToLatest() = runTest {
        helper.createDatabase(1).use { connection ->
            // db has schema version 1. insert some data using SQL queries.
            // You cannot use DAO classes because they expect the latest schema.
            connection.execSQL("select * from Account")
            connection.execSQL("insert into Option (Name, Value) VALUES('foo', 'boo')")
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
}
