package ru.alexeystarchikov.moneywallet.map_google.domain

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
