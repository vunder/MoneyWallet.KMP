package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "TransactionLocation",
    indices = [
        Index(name = "TransactionLocationIdIndex", value = ["TransactionLocationID"]),
        Index(name = "TransactionLocationParentIdIndex", value = ["ParentTransactionTransactionID"])
    ]
)
@TypeConverters(LocationSourceEnumTypeConverter::class)
data class TransactionLocation(
    @PrimaryKey
    @ColumnInfo(name = "TransactionLocationID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: UUID = emptyGuid(),

    @ColumnInfo(name = "Latitude")
    var latitude: Double = 0.0,

    @ColumnInfo(name = "Longitude")
    var longitude: Double = 0.0,

    @ColumnInfo(name = "Altitude")
    var altitude: Double? = null,

    @ColumnInfo(name = "Accuracy")
    var accuracy: Double = 0.0,

    @ColumnInfo(name = "AltitudeAccuracy")
    var altitudeAccuracy: Double? = null,

    @ColumnInfo(name = "Source", defaultValue = "0")
    var locationSource: LocationSourceEnum? = LocationSourceEnum.None
) : SyncModel() {
    fun assignData(source: TransactionLocation) {
        latitude = source.latitude
        longitude = source.longitude
        altitude = source.altitude
        accuracy = source.accuracy
        altitudeAccuracy = source.altitudeAccuracy
        locationSource = source.locationSource
    }
}
