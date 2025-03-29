package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabase.CursorFactory
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.io.asSink
import kotlinx.io.asSource
import ru.alexeystarchikov.moneywallet.application.CryptoImpl
import ru.alexeystarchikov.moneywallet.dao.ALL_MIGRATIONS
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getUserVersion
import ru.alexeystarchikov.moneywallet.dao.vacuum
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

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

    suspend fun checkDatabase(context: Context, databaseName: String): Error {
        val inputFile = context.getDatabasePath(databaseName)
        inputFile.inputStream().use { stream ->
            val header = ByteArray(15)
            stream.read(header, 0, header.size)
            if (String(header) != "SQLite format 3") {
                return Error.NotSqlite
            }
        }

        var error = Error.NoError
        val helper = DbHelper(context, context.getDatabasePath(databaseName).path, null, DB_VERSION)
        val database = helper.writableDatabase
        // Is there Android migration info
        val isAndroidDb =
            database.rawQuery("select * from sqlite_master where name='room_master_table '", null)
                .use { it.moveToNext() }
        // Is there such column
        var hasAndroidVersionColumn = false
        database.rawQuery("pragma table_info('Version')", null).use { cursor ->
            while (cursor.moveToNext())
                hasAndroidVersionColumn =
                    hasAndroidVersionColumn || cursor.getString(1) == "AndroidVersion"
        }
        var version = if (hasAndroidVersionColumn)
            database.rawQuery(
                "SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1",
                null
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
        else
            0
        if (version == 0 && helper.version < DB_VERSION) {
            version = helper.version
        }
        if (version == 0) {
            // Trying to detect database version
            try {
                val db = MoneyWalletDatabase(
                    MoneyWalletDatabaseInternal.createInstance(
                        getMoneyWalletDatabaseInternalBuilder(context, databaseName)
                    )
                )
                version = db.serviceDao.getUserVersion()
                db.close()
            } catch (exception: Exception) {
                CrashesHelper.logError(
                    exception,
                    mutableMapOf(
                        "source" to "DatabaseHelper.checkDatabase.getting_version",
                        "databaseName" to databaseName,
                        "database-path" to (database.path ?: "")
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
            database.execSQL("pragma user_version=0")
            val wrapper = SupportSQLiteDatabaseWrapper(database)
            val migrations =
                ALL_MIGRATIONS.filter { migration -> version == 0 || migration.startVersion >= version }
            for (migration in migrations) {
                if ((version == 0 || migration.startVersion >= version) && error == Error.NoError) {
                    val stepResult = runMigration(migration, wrapper)
                    if (!stepResult) {
                        error = Error.RunMigration
                        break
                    }
                }
            }
        }
        database.close()
        helper.close()
        if (error.hasNoError()) {
            try {
                error = Error.DatabaseCreate
                val db = MoneyWalletDatabase(
                    MoneyWalletDatabaseInternal.createInstance(
                        getMoneyWalletDatabaseInternalBuilder(context, databaseName)
                    )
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

    private fun runMigration(migration: Migration, database: SupportSQLiteDatabase): Boolean {
        database.beginTransaction()
        return try {
            migration.migrate(database)
            database.setTransactionSuccessful()
            true
        } catch (error: Exception) {
            val properties = mutableMapOf(
                "migration" to "${migration.startVersion}-${migration.endVersion}",
                "database-path" to (database.path ?: "")
            )
            CrashesHelper.logError(error, "runMigration", properties)
            false
        } finally {
            database.endTransaction()
        }
    }

    suspend fun prepareDatabaseBackup(
        database: IMoneyWalletDatabase,
        preferencesToBack: List<PreferenceBackupRestore>,
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        context: Context,
        outputFile: File,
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
        val databaseCopyFile = File.createTempFile("dbBackup", ".sqlite", context.cacheDir)
        context.getDatabasePath("moneywallet.sqlite").copyTo(databaseCopyFile, overwrite = true)
        Log.d("db helper", "prepare: file copy finish")

        try {
            Log.d("db helper", "prepare: disableSync start")
            DbHelper(context, databaseCopyFile.path, null, DB_VERSION)
                .use { it.disableSync() }
            Log.d("db helper", "prepare: disableSync finish")
        } catch (e: Exception) {
            CrashesHelper.logError(
                e,
                "DatabaseHelper.prepareDatabaseBackup.deprovision"
            )
            databaseCopyFile.delete()
            File(databaseCopyFile.path + "-journal").delete()
            Log.d("db helper", "prepare: error")
            return false
        }

        // Encrypting data
        val inputStream: InputStream
        return try {
            Log.d("db helper", "prepare: encrypt start")
            inputStream =
                FileInputStream(databaseCopyFile)//applicationContext.getDatabasePath("moneywallet.sqlite"))
            outputFile.outputStream().use { outputStream ->
                CryptoImpl().encrypt(
                    inputStream.asSource(),
                    outputStream.asSink()
                )
                Log.d("db helper", "prepare: encrypt finish")
            }
            inputStream.close()
            databaseCopyFile.delete()
            File(databaseCopyFile.path + "-journal").delete()
            Log.d("db helper", "prepare: finish")
            true
        } catch (e: Exception) {
            if (outputFile.exists())
                outputFile.delete()
            CrashesHelper.logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup")
            false
        }
    }

    class DbHelper(context: Context?, name: String?, factory: CursorFactory?, version: Int) :
        SQLiteOpenHelper(context, name, factory, version), AutoCloseable {
        private var _version = version
        override fun onCreate(db: SQLiteDatabase) {}
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            _version = oldVersion
        }

        val version get() = _version
    }
}
