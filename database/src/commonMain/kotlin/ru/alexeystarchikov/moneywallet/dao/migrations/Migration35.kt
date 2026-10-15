package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.models.SqlTableInfo

/**
 * Refill Transactions FTS5 table since it could be empty
 * Optimizations in TransactionFts fill script led to case that the table was empty
 */
object Migration35 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(34, 35) {
        override fun doMigrate(connection: SQLiteConnection) {
            populateTransactionFtsTable(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 21, 35)
        }

        private fun populateTransactionFtsTable(connection: SQLiteConnection) {
            connection.execSQL("DELETE FROM TransactionFts")
            connection.execSQL(
                """
                INSERT INTO TransactionFts(id, text)
                SELECT t.TransactionID,
                  COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
                  ' ' || COALESCE(r.Name,'') ||
                  ' ' || COALESCE(c.FullName,'') ||
                  ' ' || COALESCE(p.FullName,'') ||
                  ' ' || COALESCE(a.Name,'') ||
                  ' ' || COALESCE(oa.Name,'') ||
                  ' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=t.TransactionID),'') ||
                  ' ' || COALESCE((
                    SELECT group_concat(
                        COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),
                        ' '
                    )
                    FROM Split s
                    LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID
                    LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID
                    WHERE s.ParentTransactionTransactionID=t.TransactionID
                  ),'')
                FROM `Transaction` t
                LEFT JOIN Receiver r ON r.ReceiverID=t.ReceiverReceiverID
                LEFT JOIN Category c ON c.CategoryID=t.CategoryCategoryID
                LEFT JOIN Project p ON p.ProjectID=t.ProjectProjectID
                LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
                LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
                LEFT JOIN Account oa ON oa.AccountID=ot.AccountAccountID
                """.trimIndent()
            )
        }
    }
}
