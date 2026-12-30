package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Forcing Receiver.FullName update to trigger synchronization for it. The value is rebuilt from the hierarchy as
 * `Parent:Child`; a receiver with a missing parent is a root, a receiver in a parent cycle gets its own name.
 */
object Migration41 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(40, 41) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE Receiver SET FullName = NULL")
            connection.execSQL(
                """
                WITH RECURSIVE receiver_tree(Id, FullName, Level) AS (
                    SELECT r.ReceiverID, r.Name, 0 FROM Receiver r
                    WHERE r.ParentReceiverReceiverID IS NULL
                        OR NOT EXISTS(SELECT 1 FROM Receiver p WHERE p.ReceiverID = r.ParentReceiverReceiverID)
                    UNION ALL
                    SELECT r.ReceiverID, receiver_tree.FullName || ':' || r.Name, receiver_tree.Level + 1
                    FROM Receiver r JOIN receiver_tree ON r.ParentReceiverReceiverID = receiver_tree.Id
                    WHERE receiver_tree.Level < 99
                )
                UPDATE Receiver SET FullName = receiver_tree.FullName
                FROM receiver_tree WHERE receiver_tree.Id = Receiver.ReceiverID
                """.trimIndent()
            )
            connection.execSQL("UPDATE Receiver SET FullName = Name WHERE FullName IS NULL")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 27, 41)
        }
    }
}
