package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import kotlin.math.cos
import kotlin.math.pow

@Dao
abstract class ReceiverDao {
    fun add(receiver: Receiver): Int {
        receiver.id = lastReceiverId() + 1
        addReceiver(receiver)
        return receiver.id
    }

    @Query("SELECT ReceiverID from Receiver ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastReceiverId(): Int

    @Insert
    protected abstract fun addReceiver(receiver: Receiver)

    @Update
    abstract fun update(receiver: Receiver)

    @Delete
    abstract fun delete(receiver: Receiver)

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    abstract operator fun get(id: Int?): Receiver?

    @Query("SELECT * FROM Receiver ORDER BY Name")
    abstract fun all(): List<Receiver>

    @Query("SELECT EXISTS(SELECT ReceiverID FROM Receiver)")
    abstract fun hasItems(): LiveData<Boolean>

    @get:Query("SELECT * FROM Receiver ORDER BY Name")
    abstract val all: LiveData<List<Receiver>>

    @get:Query("SELECT * FROM Receiver ORDER BY Name")
    abstract val allFlow: Flow<List<Receiver>>

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun getAll(query: String): LiveData<List<Receiver>>

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun getAllFlow(query: String): Flow<List<Receiver>>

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
        return getReceivers(SimpleSQLiteQuery(query, arrayOf<Any>(lat, lat, lon, lon, fudge)))
    }

    @RawQuery(observedEntities = [ReceiverWithLocation::class])
    abstract fun getReceivers(query: SupportSQLiteQuery): List<ReceiverWithLocation>
}
