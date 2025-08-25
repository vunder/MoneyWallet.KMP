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
import cinterop.TransactionAnnotation
import cinterop.TransactionsOnMapView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocationCoordinate2D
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
        Log.d("", "LaunchedEffect(cameraPosition.value)")
        mapComponent.setChangeRegionWithCallback { p1: Double, p2: Double, p3: Double, p4: Double ->
            Log.d("", "rect $p1 $p2 $p3 $p4")
            onGeoBounds(GeoBounds(p1, p2, p3, p4))
        }
        if (cameraPosition.value != null && !cameraMoved) {
            Log.d("", "setCameraPosWithLat ${cameraPosition.value}")
            mapComponent.setCameraPosWithLat(
                cameraPosition.value!!.first,
                cameraPosition.value!!.second
            )
            cameraMoved = true
        }
    }
    LaunchedEffect(myLocationEnabled) {
        mapComponent.showsUserLocation = myLocationEnabled
    }

    UIKitView(
        factory = {
            Log.d("", "factory")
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
            mapView.removeAnnotations(mapView.annotations)

            points.forEach {
                val coordinates = kotlinx.cinterop.cValue<CLLocationCoordinate2D> {
                    latitude = it.lat
                    longitude = it.lon
                }
                val p = TransactionAnnotation(
                    coords = coordinates,
                    id = it.id.asString(),
                    name = "${it.date}: ${it.amount}",
                )
                mapView.addAnnotation(p)
            }
        },
        onRelease = { mapView ->
            Log.d("", "onRelease")
            mapView.resetCallbacks()
            mapView.camera.centerCoordinate.useContents {
                cameraState.value =
                    CameraState(latitude, longitude, mapView.camera.centerCoordinateDistance)
                Log.d("", "onRelease saving camera state ${cameraState.value}")
            }
        }
    )
}

data class CameraState(
    val lat: Double,
    val lon: Double,
    val dist: Double
)