package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection

/**
 * Update Account.AdditionalInfo date values so they can parsed without errors
 * Some values were not migrated within Migration25
 */
object Migration26 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(25, 26) {
        override fun doMigrate(connection: SQLiteConnection) {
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
            connection.updateDb(3, 14, 26)
        }
    }
}