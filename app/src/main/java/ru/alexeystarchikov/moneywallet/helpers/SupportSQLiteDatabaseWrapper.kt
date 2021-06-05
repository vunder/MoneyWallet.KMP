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

    override fun isDbLockedByCurrentThread(): Boolean {
        return database.isDbLockedByCurrentThread
    }

    override fun yieldIfContendedSafely(): Boolean {
        return database.yieldIfContendedSafely()
    }

    override fun yieldIfContendedSafely(sleepAfterYieldDelay: Long): Boolean {
        return database.yieldIfContendedSafely(sleepAfterYieldDelay)
    }

    override fun getVersion(): Int {
        return database.version
    }

    override fun setVersion(version: Int) {
        database.version = version
    }

    override fun getMaximumSize(): Long {
        return database.maximumSize
    }

    override fun setMaximumSize(numBytes: Long): Long {
        return database.setMaximumSize(numBytes)
    }

    override fun getPageSize(): Long {
        return database.pageSize
    }

    override fun setPageSize(numBytes: Long) {
        database.pageSize = numBytes
    }

    override fun query(query: String?): Cursor? {
        return query(query, null)
    }

    override fun query(query: String?, bindArgs: Array<Any>?): Cursor? {
        val params: Array<String?>? = if (bindArgs != null) arrayOfNulls(bindArgs.size) else null
        if (params != null) {
            var index = 0
            for (arg in bindArgs!!) {
                params[index++] = arg.toString()
            }
        }
        return database.rawQuery(query, params)
    }

    override fun query(query: SupportSQLiteQuery?): Cursor? {
        throw NotImplementedException("query(SupportSQLiteQuery query)")
    }

    override fun query(query: SupportSQLiteQuery?, cancellationSignal: CancellationSignal?): Cursor? {
        throw NotImplementedException("compileStatement")
    }

    @Throws(SQLException::class)
    override fun insert(table: String, conflictAlgorithm: Int, values: ContentValues): Long {
        throw NotImplementedException("insert")
    }

    override fun delete(table: String, whereClause: String, whereArgs: Array<Any>): Int {
        throw NotImplementedException("delete")
    }

    override fun update(table: String, conflictAlgorithm: Int, values: ContentValues, whereClause: String, whereArgs: Array<Any>): Int {
        throw NotImplementedException("update")
    }

    @Throws(SQLException::class)
    override fun execSQL(sql: String) {
        database.execSQL(sql)
    }

    @Throws(SQLException::class)
    override fun execSQL(sql: String, bindArgs: Array<Any>) {
        database.execSQL(sql, bindArgs)
    }

    override fun isReadOnly(): Boolean {
        return database.isReadOnly
    }

    override fun isOpen(): Boolean {
        return database.isOpen
    }

    override fun needUpgrade(newVersion: Int): Boolean {
        return database.needUpgrade(newVersion)
    }

    override fun getPath(): String {
        return database.path
    }

    override fun setLocale(locale: Locale) {
        database.setLocale(locale)
    }

    override fun setMaxSqlCacheSize(cacheSize: Int) {
        database.setMaxSqlCacheSize(cacheSize)
    }

    override fun setForeignKeyConstraintsEnabled(enable: Boolean) {
        database.setForeignKeyConstraintsEnabled(enable)
    }

    override fun enableWriteAheadLogging(): Boolean {
        return database.enableWriteAheadLogging()
    }

    override fun disableWriteAheadLogging() {
        database.disableWriteAheadLogging()
    }

    override fun isWriteAheadLoggingEnabled(): Boolean {
        return database.isWriteAheadLoggingEnabled
    }

    override fun getAttachedDbs(): List<Pair<String, String>> {
        return database.attachedDbs
    }

    override fun isDatabaseIntegrityOk(): Boolean {
        return database.isDatabaseIntegrityOk
    }

    override fun close() {
        database.close()
    }
}
