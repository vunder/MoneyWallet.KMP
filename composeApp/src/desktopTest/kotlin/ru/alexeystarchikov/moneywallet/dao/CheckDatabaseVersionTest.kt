package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Backups whose `PRAGMA user_version` disagrees with the app-written `Version.AndroidVersion`. */
class CheckDatabaseVersionTest : MigrationTestBase() {
    private val file get() = File(tempDir, "migration-test.sqlite")

    /** The Windows UWP client left user_version unset although the schema is at AndroidVersion. */
    @Test
    fun unsetUserVersionIsTakenFromAndroidVersion() = runTest {
        createBackup(schemaVersion = 20, userVersion = 0, androidVersion = 20)
        assertImports()
    }

    /** Outdated user_version: migrations already reflected in the schema must not run again. */
    @Test
    fun lowerUserVersionIsRaisedToAndroidVersion() = runTest {
        createBackup(schemaVersion = 20, userVersion = 2, androidVersion = 20)
        assertImports()
    }

    /** Same backup without Room metadata goes through the manual migration path. */
    @Test
    fun nonRoomBackupIsMigratedFromAndroidVersion() = runTest {
        createBackup(schemaVersion = 20, userVersion = 0, androidVersion = 20, isRoomDb = false)
        assertImports()
    }

    /** user_version ahead of AndroidVersion is the real schema version and must not be lowered. */
    @Test
    fun higherUserVersionIsKept() = runTest {
        createBackup(schemaVersion = 30, userVersion = 30, androidVersion = 20)
        assertImports()
    }

    /** Already up-to-date schema with a stale AndroidVersion: nothing to migrate. */
    @Test
    fun latestUserVersionIsKept() = runTest {
        createBackup(schemaVersion = DB_VERSION, userVersion = DB_VERSION, androidVersion = 20)
        assertImports()
    }

    /** Backup from a newer app version must be reported as such even if AndroidVersion is stale. */
    @Test
    fun newerUserVersionIsIncompatible() = runTest {
        createBackup(schemaVersion = DB_VERSION, userVersion = DB_VERSION + 1, androidVersion = 20)
        assertEquals(
            DatabaseHelper.Error.IncompatibleVersion,
            check(RecordingCrashLogger()).error
        )
    }

    private suspend fun createBackup(
        schemaVersion: Int,
        userVersion: Int,
        androidVersion: Int,
        isRoomDb: Boolean = true
    ) = helper.createDatabase(schemaVersion).use {
        it.execSQL(
            "INSERT INTO Version (Date, VersionMajor, VersionMinor, AndroidVersion) " +
                    "VALUES ('2021-09-28 10:59:32', 2, 28, $androidVersion)"
        )
        if (!isRoomDb)
            it.execSQL("DROP TABLE room_master_table")
        it.execSQL("PRAGMA user_version=$userVersion")
    }

    private suspend fun check(logger: RecordingCrashLogger) = DatabaseHelper.checkDatabase(
        Path(file.path),
        { Room.databaseBuilder<MoneyWalletDatabaseInternal>(file.path) },
        logger
    )

    private suspend fun assertImports() {
        val logger = RecordingCrashLogger()
        val result = check(logger)

        assertTrue(result.hasNoError(), "$result ${logger.errors}")
        assertEquals(DB_VERSION.toLong(), file.query("PRAGMA user_version"))
        assertEquals(1, file.query("SELECT COUNT(*) FROM Version WHERE VersionMajor = 2 AND VersionMinor = 28"))
        // Schema must match the latest exported one, i.e. exactly the missing migrations ran
        helper.runMigrationsAndValidate(DB_VERSION, emptyList()).close()
    }
}
