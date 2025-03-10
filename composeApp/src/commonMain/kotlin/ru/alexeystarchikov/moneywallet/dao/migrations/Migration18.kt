package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Removing from schedule history items "NothingToExecute" that are the first in the history
 */
@OptIn(ExperimentalUuidApi::class)
object Migration18 {
    @JvmStatic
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
                    cursor.getUUID(0)?.let { ids.add(it) }
            }
//            Log.d("", "ids=${ids.size}: ${ids.joinToString(", ") { it.asString() }}")

            val items2Remove = ArrayList<Uuid>(ids.size)
            ids.forEach { id ->
                connection.prepare("SELECT HistoryScheduleID, EditMode FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=? ORDER BY ProcessingDate")
                    .use { cursor ->
                        cursor.bindText(1, id.asString())
                        if (cursor.step() && cursor.getInt(1) > 6)
                            cursor.getUUID(0)?.let { items2Remove.add(it) }
                    }
            }
//            Log.d("", "items2Remove=${items2Remove.size}: ${items2Remove.joinToString(", ")}")
            items2Remove.forEach { id ->
                connection.prepare("DELETE FROM HistoryScheduledTransaction WHERE HistoryScheduleID=?")
                    .use {
                        it.bindText(1, id.asString())
                        it.step()
                    }
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 6, 18)
        }
    }
}
