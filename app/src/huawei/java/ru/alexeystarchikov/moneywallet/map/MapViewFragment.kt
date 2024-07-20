package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import com.huawei.hms.maps.CameraUpdateFactory
import com.huawei.hms.maps.HuaweiMap
import com.huawei.hms.maps.OnMapReadyCallback
import com.huawei.hms.maps.model.HeatMap
import com.huawei.hms.maps.model.HeatMapOptions
import com.huawei.hms.maps.model.LatLng
import com.huawei.hms.maps.model.MarkerOptions
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import java.util.UUID

@AndroidEntryPoint
class MapViewFragment : MapViewFragmentBase(), OnMapReadyCallback {
    private var hMap: HuaweiMap? = null
    private var _heatMap: HeatMap? = null
    private val _markers = mutableMapOf<String, UUID>()

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
        binding.hMap.onCreate(savedInstanceState?.getBundle("MapViewBundleKey"))
        binding.hMap.getMapAsync(this)
        return binding.root
    }

    override fun onStart() {
        super.onStart()

        _binding?.hMap?.onStart()
    }

    override fun onResume() {
        super.onResume()

        _binding?.hMap?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        _binding?.hMap?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()

        _binding?.hMap?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        _binding?.hMap?.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()

        _binding?.hMap?.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()

        _binding?.hMap?.onDestroy()
        hMap = null
        _binding = null
    }

    override fun doMoveMapCamera(lat: Double, lon: Double) {
        hMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 18f))
    }

    override fun onMapReady(map: HuaweiMap?) {
        hMap = map
        map?.setOnMapLoadedCallback {
            map.setOnCameraIdleListener {
                val bounds = map.projection.visibleRegion.latLngBounds
                mViewModel.setBounds(
                    GeoBounds(
                        bounds.southwest.latitude, bounds.southwest.longitude,
                        bounds.northeast.latitude, bounds.northeast.longitude
                    )
                )
            }
            map.setOnInfoWindowClickListener { marker ->
                _markers[marker.id]?.let {
                    markerClicked(it)
                }
            }

            observeMapData()
        }
        map?.uiSettings?.isZoomControlsEnabled = true
        map?.uiSettings?.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            map?.isMyLocationEnabled = true
        }
    }

    override fun onMapModeChanged(mode: MapMode) {
        if (mode == MapMode.Markers) {
            _heatMap?.remove()
            _heatMap = null
        } else {
            hMap?.clear()
            _markers.clear()
        }
    }

    override fun drawMarkers(points: List<TransactionInfo>) {
        hMap?.clear()
        hMap?.setMarkersClustering(true)
        _markers.clear()
        points.forEach {
            val marker = hMap?.addMarker(
                MarkerOptions()
                    .position(LatLng(it.lat, it.lon))
                    .clusterable(true)
                    .title("${it.date}: ${it.amount}")
            )
            if (marker != null)
                _markers[marker.id] = it.id
        }
    }

    override fun drawHeatmap(points: List<TransactionInfo>) {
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
                        "FeatureCollection" to JsonObject(mapOf("name" to JsonPrimitive("urn:ogc:def:crs:OGC:1.3:CRS84")))
                    )
                ),
                "features" to JsonArray(features)
            )
        )
        if (_heatMap == null) {
            val heatMapOptions = HeatMapOptions()
            heatMapOptions.intensity(1f)
            heatMapOptions.radius(15f)
            heatMapOptions.dataSet(geoJson.toString())
            _heatMap = hMap?.addHeatMap("heatmap", heatMapOptions)
        } else {
            _heatMap?.changeDataSet(geoJson.toString())
        }
    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}
