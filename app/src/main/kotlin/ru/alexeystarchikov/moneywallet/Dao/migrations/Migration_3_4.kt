package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

object Migration_3_4 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            var hasAndroidVersion = false
            database.query("pragma table_info('Version')").use { cursor ->
                while (cursor.moveToNext()) {
                    hasAndroidVersion = hasAndroidVersion || cursor.getString(1) == "AndroidVersion"
                }
            }
            var hasVersion: Boolean
            database.query("SELECT *FROM Version WHERE VersionMajor=2 AND VersionMinor=21").use { cursor ->
                hasVersion = cursor.moveToNext()
            }
            if (!hasAndroidVersion)
                database.execSQL("ALTER TABLE Version ADD COLUMN `AndroidVersion` INTEGER NOT NULL DEFAULT(0)")
            if (!hasVersion)
                database.execSQL("INSERT INTO Version (Date,VersionMajor,VersionMinor,AndroidVersion) VALUES('${DateTypeConverter.toString(Calendar.getInstance(Locale.getDefault()).time)}',2,21,4)")
            else
                database.execSQL("UPDATE Version SET AndroidVersion=4 WHERE VersionMajor=2 AND VersionMinor=21")
        }
    }
}