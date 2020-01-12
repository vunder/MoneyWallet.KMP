package ru.alexeystarchikov.moneywallet.Dao;

import androidx.sqlite.db.SupportSQLiteDatabase;

import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;

public class MigrationsTest {
    private static final String TEST_DB = "migration-test";

//    @Rule
//    public MigrationTestHelper helper;
//
//    public MigrationsTest() {
//        helper = new MigrationTestHelper(InstrumentationRegistry.getInstrumentation(),
//                MigrationDb.class.getCanonicalName(),
//                new FrameworkSQLiteOpenHelperFactory());
//    }
//
//    @Test
//    public void migrate1To2() throws IOException {
//        SupportSQLiteDatabase db = helper.createDatabase(TEST_DB, 1);
//
//        // db has schema version 1. insert some data using SQL queries.
//        // You cannot use DAO classes because they expect the latest schema.
//        db.execSQL(...);
//
//        // Prepare for the next version.
//        db.close();
//
//        // Re-open the database with version 2 and provide
//        // MIGRATION_1_2 as the migration process.
//        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2);
//
//        // MigrationTestHelper automatically verifies the schema changes,
//        // but you need to validate that the data was migrated properly.
//    }
}
