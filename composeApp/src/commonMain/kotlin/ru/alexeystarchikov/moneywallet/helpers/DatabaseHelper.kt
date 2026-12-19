package ru.alexeystarchikov.moneywallet.helpers

import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.ALL_MIGRATIONS
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator

object DatabaseHelper {
    /** The first bytes of every SQLite database file. */
    const val SQLITE_HEADER = "SQLite format 3"

    enum class Error {
        NoError,
        IncompatibleVersion,
        EmptyFile,
        NotSqlite,
        RunMigration,
        DatabaseCreate,
        DatabaseHelper,
        DatabaseQuery,
        Corrupted,
        NoAccess,
        InsufficientStorage,
        DecryptionFailed,
        Exception;

        fun hasNoError() = this == NoError
    }

    /** Outcome of [checkDatabase]: the error code plus the exception that caused it, if any. */
    data class CheckResult(val error: Error, val exception: Throwable? = null) {
        fun hasNoError() = error.hasNoError()
    }
    suspend fun checkDatabase(
        databaseFileFullPath: Path,
        databaseBuilderFactory: () -> RoomDatabase.Builder<MoneyWalletDatabaseInternal>,
        crashLogger: CrashLogger
    ): CheckResult {
        SystemFileSystem.source(databaseFileFullPath).use {
            val header = it.buffered().readString(SQLITE_HEADER.length.toLong())
            if (header != SQLITE_HEADER) {
                return CheckResult(Error.NotSqlite)
            }
        }

        var error = Error.NoError
        var exception: Throwable? = null
        var version = 0
        var hasAndroidVersionColumn = false
        var isAndroidDb = true
        BundledSQLiteDriver().open(databaseFileFullPath.toString()).use { sqliteConnection ->
            // Is there Android migration info
            isAndroidDb =
                sqliteConnection.prepare("select * from sqlite_master where name='room_master_table'")
                    .use { it.step() }
            // Is there such column
            sqliteConnection.prepare("pragma table_info('Version')").use { cursor ->
                while (cursor.step())
                    hasAndroidVersionColumn =
                        hasAndroidVersionColumn || cursor.getText(1) == "AndroidVersion"
            }
            version = if (hasAndroidVersionColumn)
                sqliteConnection.prepare("SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1")
                    .use { cursor ->
                        if (cursor.step())
                            cursor.getInt(0)
                        else
                            0
                    }
            else
                0

            if (version == 0) {
                // Trying to detect database version
                sqliteConnection.prepare("PRAGMA user_version;").use {
                    it.step()
                    version = it.getInt(0)
                }
            } else {
                val userVersion = sqliteConnection.prepare("PRAGMA user_version;").use {
                    it.step()
                    it.getText(0).toIntOrNull() ?: 0
                }
                if (userVersion < version)
                    sqliteConnection.execSQL("PRAGMA user_version=$version;")
                else if (isAndroidDb)
                    // Room keeps user_version up to date, AndroidVersion may be stale
                    version = userVersion
            }
            if (version > DB_VERSION)
                error = Error.IncompatibleVersion
            if (error.hasNoError() && !isAndroidDb) {
                sqliteConnection.execSQL("pragma user_version=0")
                val migrations =
                    ALL_MIGRATIONS.filter { migration -> version == 0 || migration.startVersion >= version }
                for (migration in migrations) {
                    if ((version == 0 || migration.startVersion >= version) && error == Error.NoError) {
                        exception = runMigration(migration, sqliteConnection, crashLogger)
                        if (exception != null) {
                            error = Error.RunMigration
                            break
                        }
                    }
                }
            }
            sqliteConnection.close()
        }

        if (error.hasNoError()) {
            try {
                error = Error.DatabaseCreate
                val db = MoneyWalletDatabase(
                    MoneyWalletDatabaseInternal.createInstance(databaseBuilderFactory())
                )
//                error = Error.DatabaseHelper
//                val d = db.openHelper.writableDatabase
                error = Error.DatabaseQuery
                db.accountDao.all().forEach { _ -> }
                db.close()
                error = Error.NoError
            } catch (e: Exception) {
                exception = e
                crashLogger.logError(
                    e,
                    "DatabaseHelper.checkDatabase",
                    mutableMapOf(
                        "version" to version.toString(),
                        "hasAndroidVersionColumn" to hasAndroidVersionColumn.toString(),
                        "isAndroidDb" to isAndroidDb.toString()
                    )
                )
            }
        }
        return CheckResult(error, exception)
    }

    /** Runs [migration] in a transaction; returns the failure, or null on success. */
    private suspend fun runMigration(
        migration: Migration,
        database: SQLiteConnection,
        crashLogger: CrashLogger
    ): Throwable? {
        database.execSQL("BEGIN TRANSACTION")
        return try {
            migration.migrate(database)
            database.execSQL("COMMIT TRANSACTION")
            null
        } catch (error: Exception) {
            val properties = mutableMapOf(
                "migration" to "${migration.startVersion}-${migration.endVersion}"
            )
            crashLogger.logError(error, "runMigration", properties)
            database.execSQL("ROLLBACK TRANSACTION")
            error
        }
    }

    suspend fun prepareDatabaseBackup(
        database: IMoneyWalletDatabase,
        preferencesToBack: List<PreferenceBackupRestore>,
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        databaseFileFullPath: Path,
        databaseCopyFile: Path,
        outputFilePath: Path,
        syncEnabled: Boolean,
        crashLogger: CrashLogger,
        performVacuum: Boolean = true
    ): Boolean {
        // Preparing database file
        Log.d("db helper", "prepare: start")
        PreferencesHelper.backupValues(
            reportEnumerator,
            storageProvider,
            preferencesToBack,
            database.optionDao,
            crashLogger
        )
        if (performVacuum) {
            Log.d("db helper", "prepare: vacuum")
            database.statement("VACUUM") { step() }
        }
        // WAL mode: flush pending writes (e.g. Options) into the main file before copying it
        Log.d("db helper", "prepare: writing all changes from journal to database")
        database.statement("PRAGMA wal_checkpoint(TRUNCATE)") { step() }

        Log.d("db helper", "prepare: file copy start")
//        val databaseCopyFile = "dbBackup_${Uuid.new()}.sqlite"
        SystemFileSystem.sink(databaseCopyFile).use { sink ->
            SystemFileSystem.source(databaseFileFullPath).use { source ->
                source.buffered().use { b ->
                    b.transferTo(sink)
                }
            }
        }
        Log.d("db helper", "prepare: file copy finish")

        if (syncEnabled) {
            try {
                Log.d("db helper", "prepare: disableSync start")
                BundledSQLiteDriver().open(databaseCopyFile.toString()).use { it.disableSync() }
                Log.d("db helper", "prepare: disableSync finish")
            } catch (e: Exception) {
                crashLogger.logError(
                    e,
                    "DatabaseHelper.prepareDatabaseBackup.deprovision"
                )
                SystemFileSystem.delete(databaseCopyFile)
                SystemFileSystem.delete(Path("$databaseCopyFile-journal"))
                Log.d("db helper", "prepare: error")
                return false
            }
        }

        // Encrypting data
        return try {
            Log.d("db helper", "prepare: encrypt start")
            SystemFileSystem.createDirectories(outputFilePath.parent!!)
            SystemFileSystem.source(databaseCopyFile).use { source ->
                SystemFileSystem.sink(outputFilePath).use { sink ->
                    //getCrypto().encrypt(source.buffered(), sink.buffered())
                    sink.buffered().use { s -> s.transferFrom(source) }
                    Log.d("db helper", "prepare: encrypt finish")
                }
            }
            SystemFileSystem.delete(databaseCopyFile)
            SystemFileSystem.delete(Path("$databaseCopyFile-journal"), false)
            Log.d("db helper", "prepare: finish")
            true
        } catch (e: Exception) {
            crashLogger.logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup")
            SystemFileSystem.delete(outputFilePath)
            false
        }
    }
}
