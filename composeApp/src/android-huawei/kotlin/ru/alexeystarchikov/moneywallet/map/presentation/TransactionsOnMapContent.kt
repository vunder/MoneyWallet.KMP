package ru.alexeystarchikov.moneywallet.map.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.huawei.hms.maps.CameraUpdateFactory
import com.huawei.hms.maps.HuaweiMap
import com.huawei.hms.maps.model.HeatMap
import com.huawei.hms.maps.model.HeatMapOptions
import com.huawei.hms.maps.model.LatLng
import com.huawei.hms.maps.model.MarkerOptions
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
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
    val hMap = remember { mutableStateOf<HuaweiMap?>(null) }
    val heatMap = remember { mutableStateOf<HeatMap?>(null) }
    val markers = remember { mutableStateOf<Map<String, Uuid>>(emptyMap()) }

    val scrolledToLocation = rememberSaveable { mutableStateOf(false) }

    if (!scrolledToLocation.value) {
        LaunchedEffect(Unit) {
            Log.d("", "LaunchedEffect to get location")
            viewModel.location.collect {
                Log.d("", "got location $it")
                hMap.value?.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(
                            it.first,
                            it.second
                        ), 18f
                    )
                )
                viewModel.gotLocation()
                scrolledToLocation.value = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.mode.collect {
            if (it == MapMode.Markers) {
                heatMap.value?.remove()
                heatMap.value = null
            } else {
                hMap.value?.clear()
                markers.value = emptyMap()
            }
        }
    }

    val points by viewModel.data.collectAsState(initial = emptyList())
    val mode by viewModel.mode.collectAsState()

    AndroidView(
        modifier = modifier
            .padding(contentPadding)
            .fillMaxSize(),
        factory = { context ->
            com.huawei.hms.maps.MapView(context).apply {
                onCreate(null) // savedInstanceState?.getBundle("MapViewBundleKey"))
                getMapAsync { map ->
                    hMap.value = map
                    map?.setOnMapLoadedCallback {
                        map.setOnCameraIdleListener {
                            val bounds = map.projection.visibleRegion.latLngBounds
                            viewModel.setBounds(
                                GeoBounds(
                                    bounds.southwest.latitude, bounds.southwest.longitude,
                                    bounds.northeast.latitude, bounds.northeast.longitude
                                )
                            )
                        }
                        map.setOnInfoWindowClickListener { marker ->
                            markers.value[marker.id]?.let {
                                onMarkerClick(it)
                            }
                        }
                    }
                    map?.uiSettings?.isZoomControlsEnabled = true
                    map?.uiSettings?.isMyLocationButtonEnabled = true
                    if (ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        || ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        map?.isMyLocationEnabled = true
                    }
                }
            }
        },
        update = {
            val map = hMap.value
            if (mode == MapMode.Markers) {
                heatMap.value?.let {
                    it.remove()
                    heatMap.value = null
                }
                map?.clear()
                map?.setMarkersClustering(true)
                markers.value = emptyMap()
                if (map != null) {
                    markers.value = points.associate {
                        val marker = map.addMarker(
                            MarkerOptions()
                                .position(LatLng(it.lat, it.lon))
                                .clusterable(true)
                                .title("${it.date}: ${it.amount}")
                        )
                        marker.id to it.id
                    }
                }
            } else {
                val hm = heatMap.value
                val features = points.map {
                    JsonObject(
                        mapOf(
                            "type" to JsonPrimitive("Feature"),
                            "properties" to JsonObject(mapOf("id" to JsonPrimitive(it.id.asString()))),
                            "geometry" to JsonObject(
                                mapOf(
                                    "type" to JsonPrimitive("Point"),
                                    "coordinates" to JsonArray(
                                        listOf(JsonPrimitive(it.lon), JsonPrimitive(it.lat))
                                    )
                                )
                            )
                        )
                    )
                }
                val geoJson = JsonObject(
                    mapOf(
                        "type" to JsonPrimitive("FeatureCollection"),
                        "crs" to JsonObject(
                            mapOf(
                                "type" to JsonPrimitive("name"),
                                "FeatureCollection" to JsonObject(
                                    mapOf(
                                        "name" to JsonPrimitive(
                                            "urn:ogc:def:crs:OGC:1.3:CRS84"
                                        )
                                    )
                                )
                            )
                        ),
                        "features" to JsonArray(features)
                    )
                )
                if (hm == null) {
                    val heatMapOptions = HeatMapOptions()
                    heatMapOptions.intensity(1f)
                    heatMapOptions.radius(15f)
                    heatMapOptions.dataSet(geoJson.toString())
                    heatMap.value = map?.addHeatMap("heatmap", heatMapOptions)
                }
                heatMap.value?.changeDataSet(geoJson.toString())
            }
        }
    )
}