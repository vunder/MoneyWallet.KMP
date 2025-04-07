package ru.alexeystarchikov.moneywallet.helpers

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.dao.ALL_MIGRATIONS
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getUserVersion
import ru.alexeystarchikov.moneywallet.dao.vacuum
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import kotlin.uuid.Uuid

object DatabaseHelper {
    enum class Error {
        NoError,
        IncompatibleVersion,
        NotSqlite,
        RunMigration,
        DatabaseCreate,
        DatabaseHelper,
        DatabaseQuery;

        fun hasNoError() = this == NoError
    }

    suspend fun checkDatabase(
        databaseFileFullPath: String,
        databaseBuilderFactory: () -> RoomDatabase.Builder<MoneyWalletDatabaseInternal>
    ): Error {
        SystemFileSystem.source(Path(databaseFileFullPath)).use {
            val header = it.buffered().readString(15)
            if (header != "SQLite format 3") {
                return Error.NotSqlite
            }
        }

        var error = Error.NoError
        BundledSQLiteDriver().open(databaseFileFullPath).use { sqliteConnection ->
            // Is there Android migration info
            val isAndroidDb =
                sqliteConnection.prepare("select * from sqlite_master where name='room_master_table '")
                    .use { it.step() }
            // Is there such column
            var hasAndroidVersionColumn = false
            sqliteConnection.prepare("pragma table_info('Version')").use { cursor ->
                while (cursor.step())
                    hasAndroidVersionColumn =
                        hasAndroidVersionColumn || cursor.getText(1) == "AndroidVersion"
            }
            var version = if (hasAndroidVersionColumn)
                sqliteConnection.prepare("SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1")
                    .use { cursor ->
                        if (cursor.step())
                            cursor.getInt(0)
                        else
                            0
                    }
            else
                0

            if (version == 0 && version < DB_VERSION) {
                version = DB_VERSION
            }
            if (version == 0) {
                // Trying to detect database version
                try {
                    val db = MoneyWalletDatabase(
                        MoneyWalletDatabaseInternal.createInstance(databaseBuilderFactory())
                    )
                    version = db.serviceDao.getUserVersion()
                    db.close()
                } catch (exception: Exception) {
                    CrashesHelper.logError(
                        exception,
                        mutableMapOf(
                            "source" to "DatabaseHelper.checkDatabase.getting_version",
                            "databaseFileFullPath" to databaseFileFullPath
                        ),
//                    if (File(databaseName).exists())
//                        ErrorAttachmentLog.attachmentWithBinary(
//                            File(databaseName).readBytes(),
//                            databaseName,
//                            "application/octet-stream"
//                        )
//                    else
//                        null
                    )
                }
            }
            if (version > DB_VERSION)
                error = Error.IncompatibleVersion
            if (error.hasNoError() && !isAndroidDb) {
                sqliteConnection.execSQL("pragma user_version=0")
                val migrations =
                    ALL_MIGRATIONS.filter { migration -> version == 0 || migration.startVersion >= version }
                for (migration in migrations) {
                    if ((version == 0 || migration.startVersion >= version) && error == Error.NoError) {
                        val stepResult = runMigration(migration, sqliteConnection)
                        if (!stepResult) {
                            error = Error.RunMigration
                            break
                        }
                    }
                }
            }
            sqliteConnection.close()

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
                } catch (exception: Exception) {
                    CrashesHelper.logError(
                        exception,
                        "DatabaseHelper.checkDatabase",
                        mutableMapOf(
                            "version" to version.toString(),
                            "hasAndroidVersionColumn" to hasAndroidVersionColumn.toString(),
                            "isAndroidDb" to isAndroidDb.toString()
                        )
                    )
                }
            }
            return error
        }
    }

    private fun runMigration(migration: Migration, database: SQLiteConnection): Boolean {
        database.prepare("BEGIN TRANSACTION").use { it.step() }
        return try {
            migration.migrate(database)
            database.prepare("COMMIT TRANSACTION").use { it.step() }
            true
        } catch (error: Exception) {
            val properties = mutableMapOf(
                "migration" to "${migration.startVersion}-${migration.endVersion}"
            )
            CrashesHelper.logError(error, "runMigration", properties)
            false
        } finally {
            database.prepare("ROLLBACK TRANSACTION").use { it.step() }
        }
    }

    suspend fun prepareDatabaseBackup(
        database: IMoneyWalletDatabase,
        preferencesToBack: List<PreferenceBackupRestore>,
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        databaseFileFullPath: Path,
        outputFilePath: Path,
        performVacuum: Boolean = true
    ): Boolean {
        // Preparing database file
        Log.d("db helper", "prepare: start")
        PreferencesHelper.backupValues(
            reportEnumerator,
            storageProvider,
            preferencesToBack,
            database.optionDao
        )
        if (performVacuum) {
            Log.d("db helper", "prepare: vacuum")
            database.serviceDao.vacuum()
        }

        Log.d("db helper", "prepare: file copy start")
        val databaseCopyFile = "dbBackup_${Uuid.new()}.sqlite"
        SystemFileSystem.sink(Path(databaseCopyFile)).use { sink ->
            SystemFileSystem.source(databaseFileFullPath).use { source ->
                source.buffered().transferTo(sink)
            }
        }
        Log.d("db helper", "prepare: file copy finish")

        try {
            Log.d("db helper", "prepare: disableSync start")
            BundledSQLiteDriver().open(databaseCopyFile).use { it.disableSync() }
            Log.d("db helper", "prepare: disableSync finish")
        } catch (e: Exception) {
            CrashesHelper.logError(
                e,
                "DatabaseHelper.prepareDatabaseBackup.deprovision"
            )
            SystemFileSystem.delete(Path(databaseCopyFile))
            SystemFileSystem.delete(Path("$databaseCopyFile-journal"))
            Log.d("db helper", "prepare: error")
            return false
        }

        // Encrypting data
        return try {
            Log.d("db helper", "prepare: encrypt start")
            SystemFileSystem.source(Path(databaseCopyFile)).use { source ->
                SystemFileSystem.sink(outputFilePath).use { sink ->
                    getCrypto().encrypt(source, sink)
                    Log.d("db helper", "prepare: encrypt finish")
                }
            }
            SystemFileSystem.delete(Path(databaseCopyFile))
            SystemFileSystem.delete(Path("$databaseCopyFile-journal"))
            Log.d("db helper", "prepare: finish")
            true
        } catch (e: Exception) {
            SystemFileSystem.delete(outputFilePath)
            CrashesHelper.logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup")
            false
        }
    }
}
