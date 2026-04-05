package ru.alexeystarchikov.moneywallet.map_google.presentation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.TileOverlay
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.heatmaps.HeatmapTileProvider
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.map.TransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import ru.alexeystarchikov.moneywallet.map_google.MapsHelper
import ru.alexeystarchikov.moneywallet.map_google.domain.MapMarker
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class GoogleTransactionsOnMapUseCase(context: Context) : TransactionsOnMapUseCase {
    @OptIn(MapsComposeExperimentalApi::class, ExperimentalUuidApi::class)
    @Composable
    override fun invoke(
        modifier: Modifier,
        myLocationEnabled: Boolean,
        cameraPosition: State<Pair<Double, Double>?>,
        mode: MapMode,
        points: ImmutableList<TransactionInfo>,
        onGeoBounds: (GeoBounds) -> Unit,
        onMarkerClick: (Uuid) -> Unit
    ) {
        val uiSettings by remember {
            mutableStateOf(
                MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = true
                )
            )
        }
        var properties by remember {
            mutableStateOf(
                MapProperties(isMyLocationEnabled = false, isIndoorEnabled = true)
            )
        }
        LaunchedEffect(myLocationEnabled) {
            properties = properties.copy(isMyLocationEnabled = myLocationEnabled)
        }

        val cameraPositionState = rememberCameraPositionState()
        var cameraMoved by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(cameraPosition.value) {
            if (cameraPosition.value != null && !cameraMoved) {
                cameraPositionState.move(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.fromLatLngZoom(
                            LatLng(cameraPosition.value!!.first, cameraPosition.value!!.second), 17f
                        )
                    )
                )
                cameraMoved = true
            }
        }

        LaunchedEffect(cameraPositionState) {
            snapshotFlow { cameraPositionState.position }
                .map { cameraPositionState.projection?.visibleRegion }
                .filterNotNull()
                .collect {
                    val bounds = it.latLngBounds
                    onGeoBounds(
                        GeoBounds(
                            bounds.southwest.latitude, bounds.southwest.longitude,
                            bounds.northeast.latitude, bounds.northeast.longitude
                        )
                    )
                }
        }

        GoogleMap(
            modifier = modifier,
            uiSettings = uiSettings,
            properties = properties,
            cameraPositionState = cameraPositionState
        ) {
            if (mode == MapMode.Markers) {
                val markers = remember(points) {
                    points
                        .map {
                            MapMarker(
                                it.id,
                                "${it.date}: ${it.amount}",
                                LatLng(it.lat, it.lon)
                            )
                        }
                }

                Clustering(
                    items = markers,
                    onClusterItemInfoWindowClick = {
                        onMarkerClick(it.id)
                    }
                )
            } else {
                val heatPoints = remember(points) { points.map { LatLng(it.lat, it.lon) } }

                if (heatPoints.isNotEmpty()) {
                    TileOverlay(
                        tileProvider = HeatmapTileProvider.Builder()
                            .radius(30)
                            .maxIntensity(1.0)
                            .data(heatPoints)
                            .build()
                    )
                }
            }
        }
    }

    init {
        MapsHelper.initialize(context)
    }
}
