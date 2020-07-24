package ru.alexeystarchikov.moneywallet.Cloud.Models

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.StringUtils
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
            model.ID = Integer.toString(location.id)
            model.Latitude = java.lang.Double.toString(location.latitude)
            model.Longitude = java.lang.Double.toString(location.longitude)
            model.Accuracy = java.lang.Double.toString(location.accuracy)
            if (location.altitude != null) {
                model.Altitude = java.lang.Double.toString(location.altitude!!)
            }
            if (location.altitudeAccuracy != null) {
                model.AltitudeAccuracy = java.lang.Double.toString(location.altitudeAccuracy!!)
            }
            model.Source = location.locationSource.toString()
            return model
        }

        fun toTransactionLocation(model: LocationModel): TransactionLocation {
            val location = TransactionLocation()
            location.latitude = model.Latitude!!.toDouble()
            location.longitude = model.Longitude!!.toDouble()
            location.accuracy = model.Accuracy!!.toDouble()
            if (!StringUtils.isEmpty(model.Altitude)) {
                location.altitude = model.Altitude!!.toDouble()
            }
            if (!StringUtils.isEmpty(model.AltitudeAccuracy)) {
                location.altitudeAccuracy = model.AltitudeAccuracy!!.toDouble()
            }
            location.locationSource = LocationSourceEnum.parse(model.Source)
            return location
        }
    }
}