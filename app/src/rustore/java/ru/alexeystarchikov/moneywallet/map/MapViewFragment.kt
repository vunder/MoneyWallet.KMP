package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.rustore.geo.data.LatLon
import ru.rustore.geo.data.MapLocation
import ru.rustore.geo.data.MarkerEntity
import ru.rustore.geo.data.MarkerImage

@AndroidEntryPoint
class MapViewFragment : MapViewFragmentBase() {
    private var _map: ru.rustore.geo.Map? = null

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
        binding.map.getMapAsync { map ->
            _map = map
            if (ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
//                map.setLocationSource(object : LocationSource{
//                    override fun activate() {
//                        TODO("Not yet implemented")
//                    }
//
//                    override fun activate(listener: (mapLocation: MapLocation) -> Unit) {
//                        TODO("Not yet implemented")
//                    }
//
//                    override fun deactivate() {
//                        TODO("Not yet implemented")
//                    }
//
//                    override fun setMapErrorListener(onMapError: (MapError) -> Unit) {
//                        TODO("Not yet implemented")
//                    }
//                })
            }
            map.setOnMapMoveListener { _, _, mapBounds ->
                mViewModel.setBounds(
                    GeoBounds(
                        mapBounds.southwest.latitude!!,
                        mapBounds.southwest.longitude!!,
                        mapBounds.northeast.latitude!!,
                        mapBounds.northeast.longitude!!
                    )
                )
            }
            map.setOnMarkerClickListener { id, _ ->
                markerClicked(id.toUUID())
            }

            observeMapData()
        }
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _map = null
        _binding = null
    }

    override fun doMoveMapCamera(lat: Double, lon: Double) {
        _map?.flyTo(LatLon(lat, lon), false)
    }

    override fun onMapModeChanged(mode: MapMode) {
        if (mode == MapMode.Markers) {
        } else {
            _map?.removeAllMarkers()
        }
    }

    override fun drawMarkers(points: List<Pair<GeoPos, TransactionInfo>>) {
        _map?.removeAllMarkers()
        val markers = points.map {
            MarkerEntity(
                it.second.transaction.id.asString(),
                MapLocation(it.first.lat, it.first.lon),
                ru.rustore.geo.data.PresetSrc(MarkerImage.Pin)
            )
        }
        _map?.addMarkers(markers)
    }

    override fun drawHeatmap(points: List<Pair<GeoPos, TransactionInfo>>) {
//        TODO("Not yet implemented")
    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}
