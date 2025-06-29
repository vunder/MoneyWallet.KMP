package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.fillMaxSize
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
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocationCoordinate2D
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKPointAnnotation
import platform.darwin.NSObject
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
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
    val mapComponent = remember { TransactionsOnMapView() }
    var cameraMoved by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(cameraPosition.value) {
        if (cameraPosition.value != null && !cameraMoved) {
            Log.d("", "setCameraPosWithLat ${cameraPosition.value}")
            mapComponent.setChangeRegionWithCallback { p1: Double, p2: Double, p3: Double, p4: Double ->
                Log.d("", "rect $p1 $p2 $p3 $p4")
                onGeoBounds(GeoBounds(p1, p2, p3, p4))
            }
            mapComponent.setCameraPosWithLat(
                cameraPosition.value!!.first,
                cameraPosition.value!!.second
            )
            cameraMoved = true
        }
    }

    UIKitView(
        factory = {
            Log.d("", "factory")
            mapComponent.apply {
                showsUserLocation = myLocationEnabled
            }
        },
        modifier = modifier.fillMaxSize(),
        update = { mapView ->
            Log.d("", "onUpdate with ${points.size} transactions")
//            if (myLocationEnabled)
//                mapView.showsUserLocation = true
////
//////            mapView?.setCamera(MKMapCamera.camera().setCenterCoordinate())
//////            mapView?.setMapType(MKMapTypeStandard)
//////            val cluster = MKClusterAnnotation()
//////            mapView?.addAnnotation(cluster)
////
//////            mapView.region.useContents {
//////                onGeoBounds(
//////                    GeoBounds(
//////                        center.latitude - span.latitudeDelta,
//////                        center.longitude - span.longitudeDelta,
//////                        center.latitude + span.latitudeDelta,
//////                        center.longitude + span.longitudeDelta
//////                    )
//////                )
//////            }
////
            mapView.removeAnnotations(mapView.annotations)

            points.forEach {
                val coordinates = kotlinx.cinterop.cValue<CLLocationCoordinate2D> {
                    latitude = it.lat
                    longitude = it.lon
                }
                val p = MKPointAnnotation(
                    coordinate = coordinates,
                    title = null,
                    subtitle = "${it.date}: ${it.amount}",
//                    subtitle = it.id.asString()
                )
                mapView.addAnnotation(p)
            }
        },
        onReset = {
            Log.d("", "onReset")
        },
        onRelease = { mapView ->
            Log.d("", "onRelease")
            mapView.resetChangeRegionCallback()
        }
    )
}

@OptIn(ExperimentalForeignApi::class)
internal class MapDelegate(
    private val geoBoundsChange: (GeoBounds) -> Unit,
    private val markerClick: (Uuid) -> Unit
) : NSObject(), MKMapViewDelegateProtocol {
//    @ObjCSignatureOverride
//    override fun mapView(mapView: MKMapView, regionWillChangeAnimated: Boolean) {
//        Log.d("", "regionWillChangeAnimated $regionWillChangeAnimated")
//    }

    @ObjCSignatureOverride
    override fun mapView(mapView: MKMapView, regionDidChangeAnimated: Boolean) {
        Log.d("", "regionDidChangeAnimated $regionDidChangeAnimated")
//        mapView.visibleMapRect.useContents {
//            Log.d("", "${origin.x} ${origin.y} ${origin.x + size.width} ${origin.y + size.height}")
//        }
        mapView.region.useContents {
            geoBoundsChange(
                GeoBounds(
                    center.latitude - span.latitudeDelta / 2,
                    center.longitude - span.longitudeDelta / 2,
                    center.latitude + span.latitudeDelta / 2,
                    center.longitude + span.longitudeDelta / 2
                )
            )
        }
    }

//    @ObjCSignatureOverride
//    override fun mapView(mapView: MKMapView, didSelectAnnotation: MKAnnotationProtocol) {
//        Log.d("", "didSelectAnnotation ${didSelectAnnotation.subtitle}")
////        super.mapView(mapView, didSelectAnnotation)
//        val id = didSelectAnnotation.subtitle?.toUUID() ?: return
//        if (id.isNotEmpty())
//            markerClick(id)
//    }
//
//    @ObjCSignatureOverride
//    override fun mapView(mapView: MKMapView, didDeselectAnnotation: MKAnnotationProtocol) {
//        Log.d("", "didDeselectAnnotation ${didDeselectAnnotation.subtitle}")
////        super.mapView(mapView, didSelectAnnotation)
////        val id = didSelectAnnotation.subtitle?.toUUID() ?: return
////        if (id.isNotEmpty())
////            markerClick(id)
//    }
}