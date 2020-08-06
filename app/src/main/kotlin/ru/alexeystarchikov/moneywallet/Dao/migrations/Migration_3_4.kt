package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

object Migration_3_4 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE Version ADD COLUMN `AndroidVersion` INTEGER NOT NULL DEFAULT(0)")
            database.execSQL("INSERT INTO Version (Date,VersionMajor,VersionMinor,AndroidVersion) VALUES('${DateTypeConverter.toString(Calendar.getInstance(Locale.getDefault()).time)}',2,21,4)")
        }
    }
}