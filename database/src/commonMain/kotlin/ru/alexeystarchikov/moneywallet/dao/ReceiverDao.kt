package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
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

    @get:Query("SELECT * FROM Receiver ORDER BY Name")
    val all: Flow<List<Receiver>>

    @Query("SELECT * FROM Receiver ORDER BY Name")
    suspend fun all(): List<Receiver>

    @RawQuery(observedEntities = [Receiver::class])
    fun getAllFts(query: RoomRawQuery): Flow<List<Receiver>>

    fun getAll(query: String): Flow<List<Receiver>> {
        if (query.isBlank()) return all
        return getAllFts(
            RoomRawQuery(
                "SELECT Receiver.* FROM Receiver INNER JOIN ReceiverFts ON Receiver.ReceiverID = ReceiverFts.id WHERE ReceiverFts MATCH ? ORDER BY Receiver.Name"
            ) { it.bindText(1, query) }
        )
    }

    @RawQuery(observedEntities = [ReceiverWithLocation::class])
    suspend fun getReceivers(query: RoomRawQuery): List<ReceiverWithLocation>
}
