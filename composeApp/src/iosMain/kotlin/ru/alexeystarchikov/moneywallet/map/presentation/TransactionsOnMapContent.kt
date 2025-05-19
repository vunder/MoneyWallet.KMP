package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocationCoordinate2D
import platform.MapKit.MKAnnotationProtocol
import platform.MapKit.MKAnnotationView
import platform.MapKit.MKAnnotationViewDragState
import platform.MapKit.MKMapCamera
import platform.MapKit.MKMapTypeStandard
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKPointAnnotation
import platform.MapKit.MKSelectionAccessory
import platform.UIKit.UITapGestureRecognizer
import platform.darwin.NSObject
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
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
//    let options = GMSMapViewOptions()
//    options.camera = GMSCameraPosition.camera(withLatitude: 12.952636, longitude: 77.653059, zoom: 10.0)
//
//    let mapView = GMSMapView(options: options)
//
//    // Creates a marker in the center of the map.
//    let marker = GMSMarker()
//    marker.position = CLLocationCoordinate2D(latitude: 12.952636, longitude: 77.653059)
//    marker.title = "Indiranagar"
//    marker.snippet = "Bengaluru"
//    marker.map = mapView
    UIKitView(
        factory = {
            Log.d("", "factory")
            val mapView = MKMapView().apply {
                mapType = MKMapTypeStandard
                zoomEnabled = true
                if (myLocationEnabled)
                    showsUserTrackingButton = true
                delegate = MapDelegate(onGeoBounds, onMarkerClick)
            }
            val gr = UITapGestureRecognizer()
            mapView.addGestureRecognizer(gr)

            mapView
        },
        modifier = modifier.fillMaxSize(),
        update = { mapView ->
            Log.d("", "onUpdate ${mapView.delegate}")
            if (myLocationEnabled)
                mapView.showsUserTrackingButton = true

//            mapView?.setCamera(MKMapCamera.camera().setCenterCoordinate())
//            mapView?.setMapType(MKMapTypeStandard)
//            val cluster = MKClusterAnnotation()
//            mapView?.addAnnotation(cluster)

//            mapView.region.useContents {
//                onGeoBounds(
//                    GeoBounds(
//                        center.latitude - span.latitudeDelta,
//                        center.longitude - span.longitudeDelta,
//                        center.latitude + span.latitudeDelta,
//                        center.longitude + span.longitudeDelta
//                    )
//                )
//            }
            Log.d("", "onUpdate annotations=${mapView.annotations.size}")

            mapView.removeAnnotations(mapView.annotations)

            points.forEach {
                val coordinates = kotlinx.cinterop.cValue<CLLocationCoordinate2D> {
                    latitude = it.lat
                    longitude = it.lon
                }
                val p = MKPointAnnotation(
                    coordinate = coordinates,
                    title = "${it.date}: ${it.amount}",
                    subtitle = it.id.asString()
                )
                mapView.addAnnotation(p)
            }
        },
        onReset = {
            Log.d("", "onReset")
        },
        onRelease = { mapView ->
            Log.d("", "onRelease")
            mapView.delegate = null
        }
    )
}

@OptIn(ExperimentalForeignApi::class)
internal class MapDelegate(
    private val geoBoundsChange: (GeoBounds) -> Unit,
    private val markerClick: (Uuid) -> Unit
) : NSObject(), MKMapViewDelegateProtocol {
    @ObjCSignatureOverride
    override fun mapView(mapView: MKMapView, regionWillChangeAnimated: Boolean) {
        Log.d("", "regionWillChangeAnimated $regionWillChangeAnimated")
    }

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

    override fun mapViewDidChangeVisibleRegion(mapView: MKMapView) {
//        super.mapViewDidChangeVisibleRegion(mapView)
        Log.d("", "mapViewDidChangeVisibleRegion")
    }

    @ObjCSignatureOverride
    override fun mapView(mapView: MKMapView, didSelectAnnotation: MKAnnotationProtocol) {
        Log.d("", "didSelectAnnotation ${didSelectAnnotation.subtitle}")
//        super.mapView(mapView, didSelectAnnotation)
        val id = didSelectAnnotation.subtitle?.toUUID() ?: return
        if (id.isNotEmpty())
            markerClick(id)
    }

    @ObjCSignatureOverride
    override fun mapView(mapView: MKMapView, didDeselectAnnotation: MKAnnotationProtocol) {
        Log.d("", "didDeselectAnnotation ${didDeselectAnnotation.subtitle}")
//        super.mapView(mapView, didSelectAnnotation)
//        val id = didSelectAnnotation.subtitle?.toUUID() ?: return
//        if (id.isNotEmpty())
//            markerClick(id)
    }
}