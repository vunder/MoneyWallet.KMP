package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ReceiverWithLevel
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import kotlin.uuid.Uuid

@Dao
interface ReceiverDao {
    @Insert
    suspend fun add(receiver: Receiver)

    @Update
    suspend fun update(receiver: Receiver)

    @Delete
    suspend fun delete(receiver: Receiver)

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    suspend fun get(id: Uuid?): Receiver?

    @get:Query("SELECT * FROM Receiver ORDER BY COALESCE(FullName, Name)")
    val all: Flow<List<Receiver>>

    @Query("SELECT * FROM Receiver ORDER BY COALESCE(FullName, Name)")
    suspend fun all(): List<Receiver>

    @RawQuery(observedEntities = [Receiver::class])
    fun getAllFts(query: RoomRawQuery): Flow<List<Receiver>>

    fun getAll(query: String): Flow<List<Receiver>> {
        if (query.isBlank()) return all
        return getAllFts(
            RoomRawQuery(
                "SELECT Receiver.* FROM Receiver INNER JOIN ReceiverFts ON Receiver.ReceiverID = ReceiverFts.id WHERE ReceiverFts MATCH ? ORDER BY COALESCE(Receiver.FullName, Receiver.Name)"
            ) { it.bindText(1, query) }
        )
    }

    /** All receivers as a tree: children go right after their parent. A receiver with a missing parent is a root. */
    @Query(
        """
        WITH RECURSIVE receiver_tree(Id, Path, Level) AS (
            SELECT r.ReceiverID, r.Name, 0 FROM Receiver r
            WHERE r.ParentReceiverReceiverID IS NULL
                OR NOT EXISTS(SELECT 1 FROM Receiver p WHERE p.ReceiverID=r.ParentReceiverReceiverID)
            UNION ALL
            SELECT r.ReceiverID, receiver_tree.Path || char(1) || r.Name, receiver_tree.Level + 1
            FROM Receiver r JOIN receiver_tree ON r.ParentReceiverReceiverID=receiver_tree.Id
            WHERE receiver_tree.Level < 99
        )
        SELECT receiver_tree.Level, Receiver.* FROM receiver_tree
        JOIN Receiver ON Receiver.ReceiverID=receiver_tree.Id
        ORDER BY receiver_tree.Path
        """
    )
    fun getStructured(): Flow<List<ReceiverWithLevel>>

    @Query("SELECT * FROM Receiver WHERE ParentReceiverReceiverID=:receiverId ORDER BY Name")
    suspend fun getChildren(receiverId: Uuid): List<Receiver>

    /** Receivers whose stored full name differs from the hierarchy, returned with the correct one */
    @Query(
        """
        WITH RECURSIVE receiver_tree(Id, Path, Level) AS (
            SELECT r.ReceiverID, r.Name, 0 FROM Receiver r
            WHERE r.ParentReceiverReceiverID IS NULL
                OR NOT EXISTS(SELECT 1 FROM Receiver p WHERE p.ReceiverID=r.ParentReceiverReceiverID)
            UNION ALL
            SELECT r.ReceiverID, receiver_tree.Path || ':' || r.Name, receiver_tree.Level + 1
            FROM Receiver r JOIN receiver_tree ON r.ParentReceiverReceiverID=receiver_tree.Id
            WHERE receiver_tree.Level < 99
        )
        SELECT Receiver.ReceiverID, Receiver.Name, receiver_tree.Path AS FullName, Receiver.Description,
            Receiver.ParentReceiverReceiverID, Receiver.UserId
        FROM receiver_tree JOIN Receiver ON Receiver.ReceiverID=receiver_tree.Id
        WHERE Receiver.FullName IS NOT receiver_tree.Path
        """
    )
    suspend fun getReceiversWithIncorrectFullName(): List<Receiver>

    @RawQuery(observedEntities = [ReceiverWithLocation::class])
    suspend fun getReceivers(query: RoomRawQuery): List<ReceiverWithLocation>
}
