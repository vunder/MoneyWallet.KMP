package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

fun SupportSQLiteDatabase.updateDb(major: Int, minor: Int, android: Int) {
    var hasVersion: Boolean
    this.query("SELECT *FROM Version WHERE VersionMajor=${major} AND VersionMinor=${minor}").use { cursor ->
        hasVersion = cursor.moveToNext()
    }
    if (!hasVersion)
        this.execSQL("INSERT INTO Version (Date, VersionMajor, VersionMinor, AndroidVersion) VALUES('${DateTypeConverter.toString(Calendar.getInstance(Locale.getDefault()).time)}', ${major}, ${minor}, ${android})")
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
    this.query("pragma table_info('$tableName')").use { cursor ->
        while (cursor.moveToNext()) {
            cols.add(cursor.getString(1))
        }
    }
    val columns: String = cols.joinToString(",")
    this.execSQL(String.format("INSERT INTO `%s_tmp` (%s) SELECT %s FROM `%s`", tableName, columns, columns, tableName))
    this.execSQL(String.format("DROP TABLE `%s`", tableName))
    this.execSQL(String.format("ALTER TABLE `%s_tmp` RENAME TO `%s`", tableName, tableName))
}
