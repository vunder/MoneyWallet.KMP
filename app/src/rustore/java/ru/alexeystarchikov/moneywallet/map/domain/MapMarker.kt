package ru.alexeystarchikov.moneywallet.map.domain

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import java.util.UUID

data class MapMarker(
    val id: UUID,
    val titleText: String,
    val location: LatLng,
) : ClusterItem {
    override fun getPosition(): LatLng = location
    override fun getTitle(): String = titleText
    override fun getSnippet(): String? = null
    override fun getZIndex(): Float? = null
}
