package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.statement.HttpResponse
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import org.junit.AfterClass
import ru.alexeystarchikov.moneywallet.CrashLogger

/** Shared [MigrationTestHelper] setup; cleans the db after each test and the temp folder after each class. */
abstract class MigrationTestBase {
    protected lateinit var helper: MigrationTestHelper
    protected val migrations = ALL_MIGRATIONS.toList()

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

    protected fun File.query(sql: String): Long =
        BundledSQLiteDriver().open(path).use { it.query(sql) }

    protected fun SQLiteConnection.query(sql: String): Long =
        prepare(sql).use { it.step(); it.getLong(0) }

    protected class RecordingCrashLogger : CrashLogger {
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

    companion object {
        // Gradle runs tests with the module directory as working dir
        const val SCHEMAS_DIR = "../database/schemas"
        const val FIXTURES_DIR = "src/desktopTest/databases"

        // One temp folder per test class: created on first use, deleted after the class finishes
        private var dir: File? = null
        val tempDir: File
            get() = dir ?: Files.createTempDirectory("migration-test").toFile().also { dir = it }

        @JvmStatic
        @AfterClass
        fun suiteTearDown() {
            dir?.deleteRecursively()
            dir = null
        }
    }
}
