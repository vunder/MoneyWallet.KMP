package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter

fun SQLiteConnection.updateDb(major: Int, minor: Int, android: Int) {
    var hasVersion: Boolean
    this.prepare("SELECT * FROM Version WHERE VersionMajor=${major} AND VersionMinor=${minor}")
        .use { cursor ->
            hasVersion = cursor.step()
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

fun SQLiteConnection.recreateTable(tableName: String, createSql: String) {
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

fun SQLiteConnection.getSequences(): List<Sequence> {
    val result = ArrayList<Sequence>()
    try {
        this.prepare("select * from sqlite_sequence").use { cursor ->
            while (cursor.step()) {
                val s = Sequence(
                    name = cursor.getText(0),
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
fun SQLiteConnection.getSqlInfo(): List<SqlInfo> {
    val result = ArrayList<SqlInfo>()
    this.prepare("SELECT type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND (type='trigger' OR type='index')")
        .use { cursor ->
            while (cursor.step()) {
                val s = SqlInfo(
                    type = cursor.getText(0),
                    name = cursor.getText(1),
                    tableName = cursor.getText(2),
                    sql = cursor.getText(3)
                )
                result.add(s)
            }
        }
    return result
}

/**
 * Get list of tables in database
 */
fun SQLiteConnection.getTablesInfo(): List<SqlInfo> {
    val result = ArrayList<SqlInfo>()
    this.prepare("SELECT type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND type='table'")
        .use { cursor ->
            while (cursor.step()) {
                val s = SqlInfo(
                    type = cursor.getText(0),
                    name = cursor.getText(1),
                    tableName = cursor.getText(2),
                    sql = cursor.getText(3)
                )
                result.add(s)
            }
        }
    return result
}

fun SQLiteConnection.hasNotColumn(tableName: String, columnName: String): Boolean {
    var hasColumn = false
    this.prepare("pragma table_info(`${tableName}`)").use { cursor ->
        val names = cursor.getColumnNames()
        val index = names.indexOf("name")
        while (!hasColumn && cursor.step())
            hasColumn = hasColumn || cursor.getText(index) == columnName
    }
    return !hasColumn
}

fun SQLiteConnection.tableColumns(tableName: String): List<TableColumn> {
    val result = ArrayList<TableColumn>()
    this.prepare("pragma table_info('${tableName}')")
        .use { cursor ->
            val names = cursor.getColumnNames()
            val nameIndex = names.indexOf("name")
            val typeIndex = names.indexOf("type")
            val notnullIndex = names.indexOf("notnull")
            val pkIndex = names.indexOf("pk")
            while (cursor.step())
                result.add(
                    TableColumn(
                        name = cursor.getText(nameIndex),
                        type = cursor.getText(typeIndex),
                        notNull = cursor.getInt(notnullIndex) == 1,
                        isPk = cursor.getInt(pkIndex) == 1
                    )
                )
        }
    return result
}


fun SQLiteConnection.getCreateSql(tableName: String): String =
    this.prepare("SELECT sql FROM `sqlite_master` WHERE type=\"table\" AND tbl_name=?")
        .use { cursor ->
            cursor.bindText(1, tableName)
            cursor.step()
            cursor.getText(0)
        }


class Sequence(
    var name: String,
    var seq: Int
)

class SqlInfo(
    var type: String,
    var name: String,
    var tableName: String,
    var sql: String
) {
    override fun toString(): String = sql
}

class TableColumn(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val isPk: Boolean
)
