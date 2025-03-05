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
 * Some values were not migrated to a new format after switching from Date to LocalDateTime
 */
object Migration25 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(24, 25) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val localDateTimeFormat = LocalDateTime.Format {
                year()
                char('-')
                monthNumber()
                char('-')
                dayOfMonth()
                char(' ')
                hour()
                char(':')
                minute()
                char(':')
                second()
            }
            database.query("SELECT AccountID, AdditionalInfo FROM Account").use { cursor ->
                while (cursor.moveToNext()) {
                    val info = cursor.getString(1)
                    if (info.isNullOrBlank())
                        continue

                    val updatedInfo = info.split('&')
                        .map { it.split('=') }
                        .map { values ->
                            if (values.size == 2
                                && (values[0] == "SavingStartDate" || values[0] == "SavingEndDate")
                                && values[1].contains('T')
                            ) {
                                val sourceValue = values[1]
                                val filteredValue = sourceValue
                                    .replace('T', ' ')
                                    .replace("Z", "")
                                try {
                                    val date =
                                        simpleDateFormat.parse(filteredValue) ?: return@map values
                                    val localDateTime =
                                        kotlinx.datetime.Instant.fromEpochMilliseconds(date.time)
                                            .toLocalDateTime(TimeZone.currentSystemDefault())
                                    return@map listOf(
                                        values[0],
                                        localDateTime.format(localDateTimeFormat)
                                    )
                                } catch (_: Throwable) {
                                }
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