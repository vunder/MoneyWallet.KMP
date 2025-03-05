package ru.alexeystarchikov.moneywallet.helpers

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteTransactionListener
import android.os.CancellationSignal
import android.util.Pair
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteQuery
import androidx.sqlite.db.SupportSQLiteStatement
import org.apache.poi.ss.formula.eval.NotImplementedException
import java.util.*

class SupportSQLiteDatabaseWrapper(private val database: SQLiteDatabase) : SupportSQLiteDatabase {
    override fun compileStatement(sql: String): SupportSQLiteStatement {
        throw NotImplementedException("compileStatement")
    }

    override fun beginTransaction() {
        database.beginTransaction()
    }

    override fun beginTransactionNonExclusive() {
        database.beginTransactionNonExclusive()
    }

    override fun beginTransactionWithListener(transactionListener: SQLiteTransactionListener) {
        database.beginTransactionWithListener(transactionListener)
    }

    override fun beginTransactionWithListenerNonExclusive(transactionListener: SQLiteTransactionListener) {
        database.beginTransactionWithListenerNonExclusive(transactionListener)
    }

    override fun endTransaction() {
        database.endTransaction()
    }

    override fun setTransactionSuccessful() {
        database.setTransactionSuccessful()
    }

    override fun inTransaction(): Boolean {
        return database.inTransaction()
    }

    override val isDbLockedByCurrentThread: Boolean
        get() = database.isDbLockedByCurrentThread

    override fun yieldIfContendedSafely(): Boolean {
        return database.yieldIfContendedSafely()
    }

    override fun yieldIfContendedSafely(sleepAfterYieldDelayMillis: Long): Boolean {
        return database.yieldIfContendedSafely(sleepAfterYieldDelayMillis)
    }

    override var version: Int
        get() = database.version
        set(value) {
            database.version = value
        }

    override val maximumSize: Long
        get() = database.maximumSize

    override fun setMaximumSize(numBytes: Long): Long {
        return database.setMaximumSize(numBytes)
    }

    override var pageSize: Long
        get() = database.pageSize
        set(value) {
            database.pageSize = value
        }

    override fun query(query: String): Cursor {
        return query(query, emptyArray())
    }

    override fun query(query: String, bindArgs: Array<out Any?>): Cursor {
        val params: Array<String?> = arrayOfNulls(bindArgs.size)
        var index = 0
        for (arg in bindArgs) {
            params[index++] = arg.toString()
        }
        return database.rawQuery(query, params)
    }

    override fun query(query: SupportSQLiteQuery): Cursor {
        throw NotImplementedException("query(SupportSQLiteQuery query)")
    }

    override fun query(query: SupportSQLiteQuery, cancellationSignal: CancellationSignal?): Cursor {
        throw NotImplementedException("compileStatement")
    }

    @Throws(SQLException::class)
    override fun insert(table: String, conflictAlgorithm: Int, values: ContentValues): Long {
        throw NotImplementedException("insert")
    }

    override fun delete(table: String, whereClause: String?, whereArgs: Array<out Any?>?): Int {
        throw NotImplementedException("delete")
    }

    override fun update(
        table: String,
        conflictAlgorithm: Int,
        values: ContentValues,
        whereClause: String?,
        whereArgs: Array<out Any?>?
    ): Int {
        throw NotImplementedException("update")
    }

    @Throws(SQLException::class)
    override fun execSQL(sql: String) {
        database.execSQL(sql)
    }

    override fun execSQL(sql: String, bindArgs: Array<out Any?>) {
        database.execSQL(sql, bindArgs)
    }

    override val isReadOnly: Boolean
        get() = database.isReadOnly

    override val isOpen: Boolean
        get() = database.isOpen

    override fun needUpgrade(newVersion: Int): Boolean {
        return database.needUpgrade(newVersion)
    }

    override val path: String?
        get() = database.path

    override fun setLocale(locale: Locale) {
        database.setLocale(locale)
    }

    override fun setMaxSqlCacheSize(cacheSize: Int) {
        database.setMaxSqlCacheSize(cacheSize)
    }

    override fun setForeignKeyConstraintsEnabled(enabled: Boolean) {
        database.setForeignKeyConstraintsEnabled(enabled)
    }

    override fun enableWriteAheadLogging(): Boolean {
        return database.enableWriteAheadLogging()
    }

    override fun disableWriteAheadLogging() {
        database.disableWriteAheadLogging()
    }

    override val isWriteAheadLoggingEnabled: Boolean
        get() = database.isWriteAheadLoggingEnabled

    override val attachedDbs: List<Pair<String, String>>?
        get() = database.attachedDbs

    override val isDatabaseIntegrityOk: Boolean
        get() = database.isDatabaseIntegrityOk

    override fun close() {
        database.close()
    }
}
