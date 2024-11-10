package ru.alexeystarchikov.moneywallet.map.domain

import com.benasher44.uuid.Uuid
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

data class MapMarker(
    val id: Uuid,
    val titleText: String,
    val location: LatLng,
) : ClusterItem {
    override fun getPosition(): LatLng = location
    override fun getTitle(): String = titleText
    override fun getSnippet(): String? = null
    override fun getZIndex(): Float? = null
}
