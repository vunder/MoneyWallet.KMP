package ru.alexeystarchikov.moneywallet.map

import com.google.android.gms.maps.GoogleMap
import com.huawei.hms.maps.HuaweiMap
import ru.alexeystarchikov.moneywallet.map.google.GoogleGeoMap
import ru.alexeystarchikov.moneywallet.map.google.GoogleUiSettings
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiGeoMap
import ru.alexeystarchikov.moneywallet.map.huawei.HuaweiUiSettings

class GeoMapFactory {
    fun create(huaweiMap: HuaweiMap): GeoMap {
        val huaweiUiSettings = HuaweiUiSettings(huaweiMap.uiSettings)
        return HuaweiGeoMap(huaweiUiSettings)
    }

    fun create(googleMap: GoogleMap): GeoMap {
        val googleUiSettings = GoogleUiSettings(googleMap.uiSettings)
        return GoogleGeoMap(googleUiSettings)
    }
}