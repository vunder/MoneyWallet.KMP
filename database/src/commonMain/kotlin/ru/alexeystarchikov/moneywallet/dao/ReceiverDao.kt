package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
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

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    fun getAll(query: String): Flow<List<Receiver>>

    @RawQuery(observedEntities = [ReceiverWithLocation::class])
    suspend fun getReceivers(query: RoomRawQuery): List<ReceiverWithLocation>
}
