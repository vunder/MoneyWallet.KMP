package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.TileOverlay
import com.google.android.gms.maps.model.TileOverlayOptions
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.heatmaps.HeatmapTileProvider
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import java.util.UUID

@AndroidEntryPoint
class MapViewFragment : MapViewFragmentBase(), OnMapReadyCallback {
    private var gMap: GoogleMap? = null
    private var mClusterManager: ClusterManager<MapMarker>? = null
    private var mHeatmapTileProvider: HeatmapTileProvider? = null
    private var mTileOverlay: TileOverlay? = null

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapviewBinding.inflate(inflater, container, false)
        binding.gMap.onCreate(savedInstanceState)
        binding.gMap.getMapAsync(this)
        return binding.root
    }

    override fun onMapReady(map: GoogleMap) {
        gMap = map
        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            map.isMyLocationEnabled = true
        }

        map.setOnCameraIdleListener {
            val bounds = map.projection.visibleRegion.latLngBounds
            mViewModel.setBounds(
                GeoBounds(
                    GeoPos(
                        bounds.southwest.latitude,
                        bounds.southwest.longitude
                    ), GeoPos(bounds.northeast.latitude, bounds.northeast.longitude)
                )
            )
        }
        mClusterManager = ClusterManager<MapMarker>(requireContext(), map)
        mClusterManager?.setOnClusterItemClickListener {
            false
        }
        mClusterManager?.setOnClusterItemInfoWindowClickListener {
            requireContext().startActivity(TransactionActivity.newIntent(requireContext(), it.id))
        }

        observeMapData()
    }

    override fun onStart() {
        super.onStart()
        _binding?.gMap?.onStart()
    }

    override fun onResume() {
        super.onResume()
        _binding?.gMap?.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        _binding?.gMap?.onLowMemory()
    }

    override fun onPause() {
        super.onPause()
        _binding?.gMap?.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        _binding?.gMap?.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        _binding?.gMap?.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        gMap = null
        _binding = null
    }

    override fun doMoveMapCamera(lat: Double, lon: Double) {
        gMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 17f))
    }

    override fun onMapModeChanged(mode: MapMode) {
        if (mode == MapMode.Markers) {
            mTileOverlay?.remove()
            mHeatmapTileProvider = null
        } else {
            mClusterManager?.clearItems()
            mClusterManager?.cluster()
        }
    }

    override fun drawMarkers(points: List<Pair<GeoPos, TransactionInfo>>) {
        val markers = points.map {
            MapMarker(
                it.second.transaction.id,
                "${mFormatter?.format(it.second.transaction.date)}: ${
                    it.second.currency.amountToText(
                        it.second.transaction.amount
                    )
                }",
                LatLng(it.first.lat, it.first.lon)
            )
        }
        mClusterManager?.clearItems()
        mClusterManager?.addItems(markers)
        mClusterManager?.cluster()
    }

    override fun drawHeatmap(points: List<Pair<GeoPos, TransactionInfo>>) {
        val heatPoints = points.map { LatLng(it.first.lat, it.first.lon) }
        if (mTileOverlay == null && points.isNotEmpty()) {
            mHeatmapTileProvider = HeatmapTileProvider.Builder()
                .radius(30)
                .data(heatPoints)
                .build()
            mTileOverlay =
                gMap?.addTileOverlay(TileOverlayOptions().tileProvider(mHeatmapTileProvider!!))
        } else {
            mTileOverlay?.clearTileCache()
            if (heatPoints.isNotEmpty())
                mHeatmapTileProvider?.setData(heatPoints)
        }
    }

    data class MapMarker(
        val id: UUID,
        val titleText: String,
        val location: LatLng,
    ) : ClusterItem {
        override fun getPosition(): LatLng = location
        override fun getTitle(): String = titleText
        override fun getSnippet(): String? = null
    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}
