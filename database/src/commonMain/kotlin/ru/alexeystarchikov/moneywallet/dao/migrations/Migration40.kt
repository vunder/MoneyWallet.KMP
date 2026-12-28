package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.weekdaysFrom

/**
 * Days of weekly budgets become fixed weekdays: 0 is Sunday (was 7), 1 is Monday ... 6 is Saturday.
 * Empty days meant the locale's week, so they are filled with it.
 */
object Migration40 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(39, 40) {
        override fun doMigrate(connection: SQLiteConnection) {
            val week = weekdaysFrom(currentPlatform.firstDayOfWeek)
            listOf("Budget", "HistoryBudget").forEach { table ->
                connection.execSQL("UPDATE $table SET StartDate = 0 WHERE Type = $WEEKLY AND StartDate >= 7")
                connection.execSQL("UPDATE $table SET EndDate = 0 WHERE Type = $WEEKLY AND EndDate >= 7")
                connection.execSQL(
                    "UPDATE $table SET StartDate = ${week.first()}, EndDate = ${week.last()} " +
                            "WHERE Type = $WEEKLY AND (StartDate IS NULL OR EndDate IS NULL)"
                )
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 26, 40)
        }
    }

    private const val WEEKLY = 0
}
