package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.alexeystarchikov.moneywallet.dao.migrations.*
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

    @Test
    @Throws(IOException::class)
    fun migrate1To2() {
        var db = helper.createDatabase(TEST_DB, 1)

        // db has schema version 1. insert some data using SQL queries.
        // You cannot use DAO classes because they expect the latest schema.
        db.execSQL("select * from Account")
        db.query("insert into Option (Name, Value) VALUES('foo', 'boo')")

        // Prepare for the next version.
        db.close()

        // Re-open the database with version 2 and provide
        // MIGRATION_1_2 as the migration process.
        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, Migration2.MIGRATION)

        // MigrationTestHelper automatically verifies the schema changes,
        // but you need to validate that the data was migrated properly.
    }

    @Test
    @Throws(IOException::class)
    fun migrate1To3() {
        var db = helper.createDatabase(TEST_DB, 1)

        // db has schema version 1. insert some data using SQL queries.
        // You cannot use DAO classes because they expect the latest schema.
//        db.execSQL("select * from Account");
//        db.query("insert into Tags (Name) VALUES('foo')");

        // Prepare for the next version.
        db.close()

        // Re-open the database with version 2 and provide
        // MIGRATION_1_2 as the migration process.
        db = helper.runMigrationsAndValidate(TEST_DB, 3, true, Migration3.MIGRATION)

        // MigrationTestHelper automatically verifies the schema changes,
        // but you need to validate that the data was migrated properly.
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

        helper.runMigrationsAndValidate(
            TEST_DB, DB_VERSION, true,
            Migration2.MIGRATION,
            Migration3.MIGRATION,
            Migration4.MIGRATION,
            Migration5.MIGRATION,
            Migration6.MIGRATION,
            Migration7.MIGRATION,
            Migration8.MIGRATION,
            Migration9.MIGRATION,
            Migration10.MIGRATION,
            Migration11.MIGRATION,
            Migration12.MIGRATION
        ).apply {
            val result = ArrayList<SqlInfo>()
            query("SELECT type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND type='table'").use { cursor ->
                while (cursor.moveToNext()) {
                    val s = SqlInfo(
                        type = cursor.getString(0),
                        name = cursor.getString(1),
                        tableName = cursor.getString(2),
                        sql = cursor.getString(3)
                    )
                    result.add(s)
                }
            }
            result.size
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To5() {
//        helper.createDatabase(TEST_DB, 1).apply {
//            close()
//        }

        Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MoneyWalletDatabaseInternal::class.java,
            TEST_DB
        )
            //.createFromInputStream()
            .addMigrations(
                Migration2.MIGRATION,
                Migration3.MIGRATION,
                Migration4.MIGRATION,
                Migration5.MIGRATION,
                Migration6.MIGRATION,
                Migration7.MIGRATION,
                Migration8.MIGRATION,
                Migration9.MIGRATION,
                Migration10.MIGRATION,
                Migration11.MIGRATION,
                Migration12.MIGRATION
            )
            .build().apply {
                openHelper.writableDatabase
                close()
            }
    }
}
