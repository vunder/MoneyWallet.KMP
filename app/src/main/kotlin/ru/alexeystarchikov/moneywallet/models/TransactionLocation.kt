package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.android.parcel.Parcelize

@Parcelize
@Entity(tableName = "TransactionLocation")
@TypeConverters(LocationSourceEnumTypeConverter::class)
data class TransactionLocation(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "TransactionLocationID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentTransactionTransactionID")
        var transactionId: Int = 0,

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
) : SyncModel(), Parcelable {
    fun assignData(source: TransactionLocation) {
        latitude = source.latitude
        longitude = source.longitude
        altitude = source.altitude
        accuracy = source.accuracy
        altitudeAccuracy = source.altitudeAccuracy
        locationSource = source.locationSource
    }
}