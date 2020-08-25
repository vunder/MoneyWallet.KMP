package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

fun SupportSQLiteDatabase.updateDb(major: Int, minor: Int, android: Int) {
    var hasVersion: Boolean
    database.query("SELECT *FROM Version WHERE VersionMajor=${major} AND VersionMinor=${minor}").use { cursor ->
        hasVersion = cursor.moveToNext()
    }
    if (!hasVersion)
        database.execSQL("INSERT INTO Version (Date, VersionMajor, VersionMinor, AndroidVersion) VALUES('${DateTypeConverter.toString(Calendar.getInstance(Locale.getDefault()).time)}', ${major}, ${minor}, ${android})")
    else
        database.execSQL("UPDATE Version SET AndroidVersion=${android} WHERE VersionMajor=${major} AND VersionMinor=${minor} AND AndroidVersion!=${android}")
}