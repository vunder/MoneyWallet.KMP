package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import cinterop.TransactionsOnMapView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocation
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import kotlin.uuid.Uuid

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun TransactionsOnMapContent(
    modifier: Modifier,
    myLocationEnabled: Boolean,
    cameraPosition: State<Pair<Double, Double>?>,
    mode: MapMode,
    points: ImmutableList<TransactionInfo>,
    onGeoBounds: (GeoBounds) -> Unit,
    onMarkerClick: (Uuid) -> Unit
) {
    val mapComponent = remember {
        TransactionsOnMapView().apply {
            setTransactionTapWithCallback { onMarkerClick(it!!.toUUID()) }
        }
    }
    var cameraMoved by rememberSaveable { mutableStateOf(false) }
    val cameraState = rememberSaveable { mutableStateOf<CameraState?>(null) }

    LaunchedEffect(cameraPosition.value) {
        Log.d(
            "TransactionsOnMapContent",
            "LaunchedEffect(cameraPosition.value): cameraPosition.value=${cameraPosition.value} cameraMoved=$cameraMoved"
        )
        mapComponent.setChangeRegionWithCallback { p1: Double, p2: Double, p3: Double, p4: Double ->
            Log.d("TransactionsOnMapContent", "rect $p1 $p2 $p3 $p4")
            onGeoBounds(GeoBounds(p1, p2, p3, p4))
        }
        if (cameraPosition.value != null && !cameraMoved) {
            Log.d("TransactionsOnMapContent", "setCameraPosWithLat ${cameraPosition.value}")
            mapComponent.setCameraPosWithLat(
                cameraPosition.value!!.first,
                cameraPosition.value!!.second
            )
            cameraMoved = true
        } else if (cameraPosition.value == null && !cameraMoved) {
            Log.d("TransactionsOnMapContent", "triggering current region")
            mapComponent.triggerCurrentRegion()
        }
    }
    LaunchedEffect(myLocationEnabled) {
        mapComponent.showsUserLocation = myLocationEnabled
    }

    if (mode == MapMode.Markers) {
        mapComponent.clearOverlays()
    } else {
        mapComponent.clearAnnotations()
    }

    UIKitView(
        factory = {
            Log.d("TransactionsOnMapContent", "factory")
            mapComponent.apply {
                showsUserLocation = myLocationEnabled
                cameraState.value?.let { state ->
                    mapComponent.restoreCameraPosWithLat(state.lat, state.lon, state.dist)
                    cameraState.value = null
                }
            }
        },
        modifier = modifier,
        update = { mapView ->
            if (mode == MapMode.Markers) {
                mapView.clearAnnotations()
                points.forEach {
                    mapView.addNewAnnotationWithLat(
                        it.lat,
                        it.lon,
                        it.id.asString(),
                        "${it.date}: ${it.amount}"
                    )
                }
            } else {
                val locations = points.map { CLLocation(it.lat, it.lon) }
                mapView.addHeatOverlayWithLocations(locations)
            }
        },
        onRelease = { mapView ->
            Log.d("TransactionsOnMapContent", "onRelease")
            mapView.resetCallbacks()
            mapView.camera.centerCoordinate.useContents {
                cameraState.value =
                    CameraState(latitude, longitude, mapView.camera.centerCoordinateDistance)
                Log.d(
                    "TransactionsOnMapContent",
                    "onRelease saving camera state ${cameraState.value}"
                )
            }
        }
    )
}

data class CameraState(
    val lat: Double,
    val lon: Double,
    val dist: Double
)
