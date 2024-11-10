package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.benasher44.uuid.Uuid
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Serializable
@Entity(
    tableName = "TransactionLocation",
    indices = [
        Index(name = "TransactionLocationIdIndex", value = ["TransactionLocationID"]),
        Index(name = "TransactionLocationParentIdIndex", value = ["ParentTransactionTransactionID"])
    ]
)
@TypeConverters(LocationSourceEnumTypeConverter::class)
data class TransactionLocation(
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "TransactionLocationID")
    var id: Uuid = emptyGuid(),

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: Uuid = emptyGuid(),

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
) : SyncModel()
