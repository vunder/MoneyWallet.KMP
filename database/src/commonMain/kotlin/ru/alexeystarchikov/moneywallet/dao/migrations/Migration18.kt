package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import kotlin.uuid.Uuid

/**
 * Removing from schedule history items "NothingToExecute" that are the first in the history
 */
object Migration18 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(17, 18) {
        override fun doMigrate(connection: SQLiteConnection) {
            val sql = """
             WITH foo(id) AS (
             SELECT  ParentScheduledTransactionID
             FROM HistoryScheduledTransaction
             GROUP BY ParentScheduledTransactionID
             HAVING COUNT(*)>1
             )

             SELECT * FROM foo
             WHERE (SELECT EditMode FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=foo.id ORDER BY ProcessingDate)>6
             """
            // Getting scheduled transactions
            val ids = ArrayList<Uuid>()
            connection.prepare(sql).use { cursor ->
                while (cursor.step())
                    ids.add(Uuid.parse(cursor.getText(0)))
            }
//            Log.d("", "ids=${ids.size}: ${ids.joinToString(", ") { it.asString() }}")

            val items2Remove = ArrayList<Uuid>(ids.size)
            ids.forEach { id ->
                connection.prepare("SELECT HistoryScheduleID, EditMode FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=? ORDER BY ProcessingDate")
                    .use { cursor ->
                        cursor.bindText(1, id.toString().uppercase())
                        if (cursor.step() && cursor.getInt(1) > 6)
                            items2Remove.add(Uuid.parse(cursor.getText(0)))
                    }
            }
//            Log.d("", "items2Remove=${items2Remove.size}: ${items2Remove.joinToString(", ")}")
            items2Remove.forEach { id ->
                connection.prepare("DELETE FROM HistoryScheduledTransaction WHERE HistoryScheduleID=?")
                    .use {
                        it.bindText(1, id.toString().uppercase())
                        it.step()
                    }
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 6, 18)
        }
    }
}
