package ru.alexeystarchikov.moneywallet.dao.migrations

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.SqlColumnInfo
import ru.alexeystarchikov.moneywallet.models.SqlSequence
import ru.alexeystarchikov.moneywallet.models.SqlTableInfo

fun SupportSQLiteDatabase.updateDb(major: Int, minor: Int, android: Int) {
    var hasVersion: Boolean
    this.query("SELECT * FROM Version WHERE VersionMajor=${major} AND VersionMinor=${minor}")
        .use { cursor ->
            hasVersion = cursor.moveToNext()
        }
    if (!hasVersion)
        this.execSQL("""
            INSERT INTO Version
                (Date, VersionMajor, VersionMinor, AndroidVersion)
            VALUES
                ('${DateTypeConverter.toString(currentLocalDateTime())}', ${major}, ${minor}, ${android})
        """)
    else
        this.execSQL("UPDATE Version SET AndroidVersion=${android} WHERE VersionMajor=${major} AND VersionMinor=${minor} AND AndroidVersion!=${android}")
}

fun SupportSQLiteDatabase.recreateTable(tableName: String, createSql: String) {
    if (!createSql.contains(tableName)) {
//                throw new Exception("\"" + tableName + "\" does not exist in SQL statement \"" + createSql + "\"");
        return
    }
    this.execSQL(createSql.replace("`$tableName`", "`${tableName}_tmp`"))
    val cols = ArrayList<String>()
//    this.query("pragma table_info('$tableName')").use { cursor ->
//        while (cursor.moveToNext()) {
//            cols.add(cursor.getString(1))
//        }
//    }
    val pattern = "`${tableName}`"
    val sourceString =
        createSql.substring(createSql.indexOf(pattern) + pattern.length).replace("(", "")
            .replace(")", "")
    cols.addAll(
        sourceString.split(',')
            .map { x -> x.trim() }
            .map { x -> x.substring(x.indexOf('`') + 1) }
            .map { x -> x.substring(0, x.indexOf('`')) }
    )
    val columns: String = cols.joinToString(",") { x -> "`${x}`" }
    this.execSQL("INSERT INTO `${tableName}_tmp` (${columns}) SELECT $columns FROM `${tableName}`")
    this.execSQL("DROP TABLE `${tableName}`")
    this.execSQL("ALTER TABLE `${tableName}_tmp` RENAME TO `${tableName}`")
}

fun SupportSQLiteDatabase.getSequences(): List<SqlSequence> {
    val result = ArrayList<SqlSequence>()
    try {
        this.query("select * from sqlite_sequence").use { cursor ->
            while (cursor.moveToNext()) {
                val s = SqlSequence(
                    name = cursor.getString(0),
                    seq = cursor.getInt(1)
                )
                result.add(s)
            }
        }
    } catch (ignored: Exception) {
    }
    return result
}

/**
 * Get list of triggers and indices
 */
fun SupportSQLiteDatabase.getSqlInfo(): List<SqlTableInfo> {
    val result = ArrayList<SqlTableInfo>()
    this.query("SELECT rootpage, type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND (type='trigger' OR type='index')")
        .use { cursor ->
            while (cursor.moveToNext()) {
                val s = SqlTableInfo(
                    rootPage = cursor.getInt(0),
                    type = cursor.getString(1),
                    name = cursor.getString(2),
                    tableName = cursor.getString(3),
                    sql = cursor.getString(4)
                )
                result.add(s)
            }
        }
    return result
}

/**
 * Get list of tables in database
 */
fun SupportSQLiteDatabase.getTablesInfo(): List<SqlTableInfo> {
    val result = ArrayList<SqlTableInfo>()
    this.query("SELECT rootpage, type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND type='table'")
        .use { cursor ->
            while (cursor.moveToNext()) {
                val s = SqlTableInfo(
                    rootPage = cursor.getInt(0),
                    type = cursor.getString(1),
                    name = cursor.getString(2),
                    tableName = cursor.getString(3),
                    sql = cursor.getString(4)
                )
                result.add(s)
            }
        }
    return result
}

/**
 * Get list of tables in database
 */
fun SQLiteDatabase.getTablesInfo(): List<SqlTableInfo> {
    val result = ArrayList<SqlTableInfo>()
    this.rawQuery(
        "SELECT rootpage, type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND type='table'",
        null
    )
        .use { cursor ->
            while (cursor.moveToNext()) {
                val s = SqlTableInfo(
                    rootPage = cursor.getInt(0),
                    type = cursor.getString(1),
                    name = cursor.getString(2),
                    tableName = cursor.getString(3),
                    sql = cursor.getString(4)
                )
                result.add(s)
            }
        }
    return result
}

fun SupportSQLiteDatabase.hasNotColumn(tableName: String, columnName: String): Boolean {
    var hasColumn = false
    this.query("pragma table_info(`${tableName}`)").use { cursor ->
        val index = cursor.getColumnIndex("name")
        while (!hasColumn && cursor.moveToNext())
            hasColumn = hasColumn || cursor.getString(index) == columnName
    }
    return !hasColumn
}

fun SupportSQLiteDatabase.tableColumns(tableName: String): List<SqlColumnInfo> {
    val result = ArrayList<SqlColumnInfo>()
    this.query("pragma table_info('${tableName}')")
        .use { cursor ->
            while (cursor.moveToNext())
                result.add(
                    SqlColumnInfo(
                        id = cursor.getInt(cursor.getColumnIndex("cid")),
                        name = cursor.getString(cursor.getColumnIndex("name")),
                        type = cursor.getString(cursor.getColumnIndex("type")),
                        notNull = cursor.getInt(cursor.getColumnIndex("notnull")) == 1,
                        isPK = cursor.getInt(cursor.getColumnIndex("pk")) == 1
                    )
                )
        }
    return result
}

fun SQLiteDatabase.tableColumns(tableName: String): List<SqlColumnInfo> {
    val result = ArrayList<SqlColumnInfo>()
    this.rawQuery("pragma table_info('${tableName}')", null)
        .use { cursor ->
            while (cursor.moveToNext())
                result.add(
                    SqlColumnInfo(
                        id = cursor.getInt(cursor.getColumnIndex("cid")),
                        name = cursor.getString(cursor.getColumnIndex("name")),
                        type = cursor.getString(cursor.getColumnIndex("type")),
                        notNull = cursor.getInt(cursor.getColumnIndex("notnull")) == 1,
                        isPK = cursor.getInt(cursor.getColumnIndex("pk")) == 1
                    )
                )
        }
    return result
}

fun SupportSQLiteDatabase.getCreateSql(tableName: String): String =
    this.query(
        "SELECT sql FROM `sqlite_master` WHERE type=\"table\" AND tbl_name=?",
        arrayOf(tableName)
    )
        .use { cursor ->
            cursor.moveToNext()
            cursor.getString(0)
        }

//
//class Sequence(
//    var name: String,
//    var seq: Int
//)
//
//class SqlInfo(
//    var type: String,
//    var name: String,
//    var tableName: String,
//    var sql: String
//) {
//    override fun toString(): String = sql
//}
//
//class TableColumn(
//    val name: String,
//    val type: String,
//    val notNull: Boolean,
//    val isPk: Boolean
//)
