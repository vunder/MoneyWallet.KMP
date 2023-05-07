//package ru.alexeystarchikov.moneywallet.map
//
//import android.Manifest
//import android.content.pm.PackageManager
//import android.os.Bundle
//import android.view.LayoutInflater
//import android.view.View
//import android.view.ViewGroup
//import androidx.core.app.ActivityCompat
//import androidx.lifecycle.lifecycleScope
//import dagger.hilt.android.AndroidEntryPoint
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.launch
//import kotlinx.serialization.json.JsonArray
//import kotlinx.serialization.json.JsonObject
//import kotlinx.serialization.json.JsonPrimitive
//import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
//import ru.alexeystarchikov.moneywallet.helpers.asString
//import ru.alexeystarchikov.moneywallet.helpers.toUUID
//import ru.rustore.geo.data.LatLon
//import ru.rustore.geo.data.MapCameraOptions
//import ru.rustore.geo.data.MapLocation
//import ru.rustore.geo.data.MarkerEntity
//import ru.rustore.geo.data.MarkerImage
//import ru.rustore.geo.data.PresetSrc
//import ru.rustore.geo.data.layers.GeojsonSource
//
//@AndroidEntryPoint
//class MapViewFragment : MapViewFragmentBase() {
//    private var _map: ru.rustore.geo.Map? = null
//
//    private var _binding: FragmentMapviewBinding? = null
//    private val binding get() = _binding!!
//
//    override fun onCreateView(
//        inflater: LayoutInflater,
//        container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
//
//        binding.map.getMapAsync { map ->
//            _map = map
//            if (ActivityCompat.checkSelfPermission(
//                    requireContext(),
//                    Manifest.permission.ACCESS_FINE_LOCATION
//                ) == PackageManager.PERMISSION_GRANTED
//                || ActivityCompat.checkSelfPermission(
//                    requireContext(),
//                    Manifest.permission.ACCESS_COARSE_LOCATION
//                ) == PackageManager.PERMISSION_GRANTED
//            ) {
////                map.setLocationSource(object : LocationSource{
////                    override fun activate() {
////                        TODO("Not yet implemented")
////                    }
////
////                    override fun activate(listener: (mapLocation: MapLocation) -> Unit) {
////                        TODO("Not yet implemented")
////                    }
////
////                    override fun deactivate() {
////                        TODO("Not yet implemented")
////                    }
////
////                    override fun setMapErrorListener(onMapError: (MapError) -> Unit) {
////                        TODO("Not yet implemented")
////                    }
////                })
//            }
//            map.setOnMapMoveListener { _, _, mapBounds ->
//                mViewModel.setBounds(
//                    GeoBounds(
//                        mapBounds.southwest.latitude!!,
//                        mapBounds.southwest.longitude!!,
//                        mapBounds.northeast.latitude!!,
//                        mapBounds.northeast.longitude!!
//                    )
//                )
//            }
//            map.setOnMarkerClickListener { id, _ ->
//                markerClicked(id.toUUID())
//            }
//
//            observeMapData()
//        }
//
//        return binding.root
//    }
//
//    override fun onDestroyView() {
//        super.onDestroyView()
//        _map = null
//        _binding = null
//    }
//
//    override fun doMoveMapCamera(lat: Double, lon: Double) {
//        if (_map == null)
//            return
//        lifecycleScope.launch {
//            delay(100)
//            _map?.flyTo(LatLon(lat, lon), false, 0, MapCameraOptions(zoom = 16f))
//        }
//    }
//
//    override fun onMapModeChanged(mode: MapMode) {
//        if (mode == MapMode.Markers) {
//            _map?.removeSource("heatmap")
//        } else {
//            _map?.removeAllMarkers()
//        }
//    }
//
//    override fun drawMarkers(points: List<Pair<GeoPos, TransactionInfo>>) {
//        _map?.removeAllMarkers()
//        val markers = points.map {
//            MarkerEntity(
//                it.second.transaction.id.asString(),
//                MapLocation(it.first.lat, it.first.lon),
//                PresetSrc(MarkerImage.Pin)
//            )
//        }
//        _map?.addMarkers(markers)
//    }
//
//    override fun drawHeatmap(points: List<Pair<GeoPos, TransactionInfo>>) {
//        _map?.removeSource("heatmap")
//        if (points.isEmpty())
//            return
//        val features = points.map {
//            JsonObject(
//                mapOf(
//                    "type" to JsonPrimitive("Feature"),
//                    "properties" to JsonObject(mapOf("id" to JsonPrimitive(it.second.transaction.id.asString()))),
//                    "geometry" to JsonObject(
//                        mapOf(
//                            "type" to JsonPrimitive("Point"),
//                            "coordinates" to JsonArray(
//                                listOf(JsonPrimitive(it.first.lon), JsonPrimitive(it.first.lat))
//                            )
//                        )
//                    )
//                )
//            )
//        }
//        val geoJson = JsonObject(
//            mapOf(
//                "type" to JsonPrimitive("FeatureCollection"),
//                "crs" to JsonObject(
//                    mapOf(
//                        "type" to JsonPrimitive("name"),
//                        "FeatureCollection" to JsonObject(mapOf("name" to JsonPrimitive("urn:ogc:def:crs:OGC:1.3:CRS84")))
//                    )
//                ),
//                "features" to JsonArray(features)
//            )
//        )
//        _map?.addMapDataSource(GeojsonSource("heatmap", geoJson.toString().toByteArray()))
//    }
//
//    companion object {
//        fun newInstance(): MapViewFragment =
//            MapViewFragment().apply {
//                arguments = Bundle()
//            }
//    }
//}
