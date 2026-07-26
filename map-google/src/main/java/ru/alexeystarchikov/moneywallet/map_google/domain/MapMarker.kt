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
    override val position: LatLng = location
    override val title: String = titleText
    override val snippet: String? = null
    override val zIndex: Float? = null
}
