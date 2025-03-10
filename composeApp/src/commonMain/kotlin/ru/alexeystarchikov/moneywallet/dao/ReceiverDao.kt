package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import kotlin.math.cos
import kotlin.math.pow
import kotlin.uuid.Uuid

@Dao
abstract class ReceiverDao {
    fun add(receiver: Receiver) {
        receiver.id = Uuid.new()
        addReceiver(receiver)
    }

    @Insert
    protected abstract fun addReceiver(receiver: Receiver)

    @Update
    abstract fun update(receiver: Receiver)

    @Delete
    abstract fun delete(receiver: Receiver)

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    abstract operator fun get(id: Uuid?): Receiver?

    @Query("SELECT EXISTS(SELECT ReceiverID FROM Receiver)")
    abstract fun hasItems(): Flow<Boolean>

    @get:Query("SELECT * FROM Receiver ORDER BY Name")
    abstract val all: Flow<List<Receiver>>

    @Query("SELECT * FROM Receiver ORDER BY Name")
    abstract fun all(): List<Receiver>

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun getAll(query: String): Flow<List<Receiver>>

    @Query("SELECT * FROM Receiver WHERE Name=:name LIMIT 1")
    abstract fun findExact(name: String?): Receiver?

    fun getClosestReceivers(lat: Double, lon: Double): List<ReceiverWithLocation> {
        val fudge = cos(Math.toRadians(lat)).pow(2.0)
        val query = """SELECT Receiver.*, Latitude, Longitude FROM (
               SELECT ReceiverReceiverID, Latitude, Longitude, min(d) as min_d FROM (
                  SELECT
                     ((?-Latitude)*(?-Latitude)+(?-Longitude)*(?-Longitude)*?) AS d,
                     `Transaction`.*,
                     Latitude, Longitude
                  FROM TransactionLocation
                  INNER JOIN `Transaction` ON `Transaction`.TransactionID=TransactionLocation.ParentTransactionTransactionID
                  WHERE `Transaction`.ReceiverReceiverID IS NOT NULL
               )
               GROUP BY ReceiverReceiverID
               ORDER BY min_d
               LIMIT 5
            )
            INNER JOIN Receiver ON Receiver.ReceiverID=ReceiverReceiverID"""
        return getReceivers(
            RoomRawQuery(query) {
                it.bindDouble(1, lat)
                it.bindDouble(2, lat)
                it.bindDouble(3, lon)
                it.bindDouble(4, lon)
                it.bindDouble(5, fudge)
            }
        )
    }

    @RawQuery(observedEntities = [ReceiverWithLocation::class])
    abstract fun getReceivers(query: RoomRawQuery): List<ReceiverWithLocation>
}
