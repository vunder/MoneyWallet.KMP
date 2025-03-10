package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import kotlinx.datetime.Instant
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
        override fun doMigrate(connection: SQLiteConnection) {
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
            connection.prepare("SELECT AccountID, AdditionalInfo FROM Account").use { cursor ->
                while (cursor.step()) {
                    if (cursor.isNull(1))
                        continue
                    val info = cursor.getText(1)
                    if (info.isBlank())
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
                                        Instant.fromEpochMilliseconds(date.time)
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
                        connection.prepare("UPDATE Account SET AdditionalInfo=? WHERE AccountID=?")
                            .use {
                                it.bindText(1, updatedInfo)
                                it.bindText(2, cursor.getText(0))
                                it.step()
                            }
                    }
                }
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 13, 25)
        }
    }
}