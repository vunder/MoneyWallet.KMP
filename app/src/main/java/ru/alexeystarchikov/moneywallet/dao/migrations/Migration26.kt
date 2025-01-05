package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Update Account.AdditionalInfo date values so they can parsed without errors
 * Some values were not migrated within Migration25
 */
object Migration26 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(25, 26) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.query("SELECT AccountID, AdditionalInfo FROM Account").use { cursor ->
                while (cursor.moveToNext()) {
                    val info = cursor.getString(1)
                    if (info.isNullOrBlank())
                        continue

                    val updatedInfo = info.split('&')
                        .map { it.split('=') }
                        .map { values ->
                            if (values.size == 2
                                && values[1].contains('T') && values[1].endsWith('Z')
                                && values[1].contains(':') && values[1].contains('-')
                            ) {
                                val sourceValue = values[1]
                                val filteredValue = sourceValue
                                    .replace('T', ' ')
                                    .replace("Z", "")
                                return@map listOf(
                                    values[0],
                                    filteredValue
                                )
                            }
                            return@map values
                        }
                        .joinToString("&") { it.joinToString("=") }
                    if (info != updatedInfo) {
                        database.execSQL(
                            "UPDATE Account SET AdditionalInfo=? WHERE AccountID=?",
                            arrayOf(updatedInfo, cursor.getString(0))
                        )
                    }
                }
            }
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 13, 25)
        }
    }
}