package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.RoomRawQuery
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow

suspend fun ReceiverDao.getClosestReceivers(lat: Double, lon: Double): List<ReceiverWithLocation> {
    val fudge = cos(lat * PI / 180).pow(2.0)
    val query = """
        SELECT Receiver.*, Latitude, Longitude FROM (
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