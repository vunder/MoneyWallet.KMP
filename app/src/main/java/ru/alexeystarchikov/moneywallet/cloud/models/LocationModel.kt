package ru.alexeystarchikov.moneywallet.cloud.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

@Parcelize
class LocationModel(
    var ID: String? = null,
    var Latitude: String? = null,
    var Longitude: String? = null,
    var Accuracy: String? = null,
    var Altitude: String? = null,
    var AltitudeAccuracy: String? = null,
    var Source: String? = null
) : Parcelable {

    companion object {
        fun toLocationModel(location: TransactionLocation?): LocationModel? {
            if (location == null) return null
            val model = LocationModel()
            model.ID = location.id.asString()
            model.Latitude = location.latitude.toString()
            model.Longitude = location.longitude.toString()
            model.Accuracy = location.accuracy.toString()
            if (location.altitude != null) {
                model.Altitude = (location.altitude!!).toString()
            }
            if (location.altitudeAccuracy != null) {
                model.AltitudeAccuracy = (location.altitudeAccuracy!!).toString()
            }
            model.Source = location.locationSource.toString()
            return model
        }

        fun toTransactionLocation(model: LocationModel): TransactionLocation {
            val location = TransactionLocation()
            location.latitude = model.Latitude!!.toDouble()
            location.longitude = model.Longitude!!.toDouble()
            location.accuracy = model.Accuracy!!.toDouble()
            if (!model.Altitude.isNullOrBlank()) {
                location.altitude = model.Altitude!!.toDouble()
            }
            if (!model.AltitudeAccuracy.isNullOrBlank()) {
                location.altitudeAccuracy = model.AltitudeAccuracy!!.toDouble()
            }
            location.locationSource = LocationSourceEnum.parse(model.Source)
            return location
        }
    }
}
