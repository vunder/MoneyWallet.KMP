package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.clustering.Cluster
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.clustering.view.DefaultClusterRenderer
import com.google.maps.android.ui.IconGenerator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import java.util.UUID

@AndroidEntryPoint
class MapViewFragment : FragmentBase(), OnMapReadyCallback {
    private var gMap: GoogleMap? = null
    private val mViewModel: MapViewModel by activityViewModels()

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
        )
            map.isMyLocationEnabled = true

        val gLatLng = LatLng(50.053415364048966, 14.431938417255878)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(gLatLng, 17f))

        val boundariesListener = BoundariesListener(map)
        val clusterManager = ClusterManager<MapMarker>(requireContext(), map)
        clusterManager.setOnClusterItemClickListener {
            false
        }
        clusterManager.setOnClusterItemInfoWindowClickListener {
            requireContext().startActivity(TransactionActivity.newIntent(requireContext(), it.id))
        }
//        val mapRenderer = MapMarkersRenderer(
//            context = this,
//            callback = this,
//            map = map,
//            clusterManager = clusterManager
//        )
//        clusterManager.renderer = mapRenderer

        lifecycleScope.launch {
            boundariesListener.boundariesFlow
                .flatMapLatest { bounds ->
                    mViewModel.get(
                        bounds.northeast.latitude,
                        bounds.northeast.longitude,
                        bounds.southwest.latitude,
                        bounds.southwest.longitude
                    ).map { bounds to it }
                }
                .collect { (bounds, transactions) ->
//                    map.clear()
                    val markers = transactions
                        .map {
                            LatLng(
                                it.location.latitude,
                                it.location.longitude
                            ) to it.transaction
                        }
                        .filter { bounds.contains(it.first) }
                        .map {
//                            map.addMarker(
//                                MarkerOptions()
//                                    .position(it.first)
//                                    .title("${it.second.date}: ${it.second.amount}")
//                            )
                            MapMarker(
                                it.second.id,
                                "${it.second.date}: ${it.second.amount}",
                                it.first
                            )
                        }
                    clusterManager.clearItems()
                    clusterManager.addItems(markers)
                    clusterManager.cluster()
                }
        }
    }

    internal class BoundariesListener(
        private val map: GoogleMap,
    ) : GoogleMap.OnCameraIdleListener {

        private val _boundariesFlow = MutableSharedFlow<LatLngBounds>(
            replay = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
        val boundariesFlow: Flow<LatLngBounds> = _boundariesFlow

        override fun onCameraIdle() {
            val boundaries = map.projection.visibleRegion.latLngBounds
            _boundariesFlow.tryEmit(boundaries)
        }

        init {
            map.setOnCameraIdleListener(this)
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

//    class MapMarkersRenderer(
//        private val context: Context,
//        map: GoogleMap,
//        clusterManager: ClusterManager<MapMarker>,
//    ) : DefaultClusterRenderer<MapMarker>(context, map, clusterManager) {
//
//        private val mapMarkerView: MapMarkerView = MapMarkerView(context)
//        private val markerIconGenerator = IconGenerator(context)
//
//        init {
//            markerIconGenerator.setBackground(null)
//            markerIconGenerator.setContentView(mapMarkerView)
//        }
//
//        override fun onBeforeClusterItemRendered(
//            clusterItem: MapMarker,
//            markerOptions: MarkerOptions
//        ) {
//            val data = getItemIcon(clusterItem)
//            markerOptions
//                .icon(data.bitmapDescriptor)
//                .anchor(data.anchorU, data.anchorV)
//        }
//
//        override fun onClusterItemUpdated(clusterItem: MapMarker, marker: Marker) {
//            val data = getItemIcon(clusterItem)
//            marker.setIcon(data.bitmapDescriptor)
//            marker.setAnchor(data.anchorU, data.anchorV)
//        }
//
//        override fun onBeforeClusterRendered(
//            cluster: Cluster<MapMarker>,
//            markerOptions: MarkerOptions
//        ) {
//            val data = getClusterIcon(cluster)
//            markerOptions
//                .icon(data.bitmapDescriptor)
//                .anchor(data.anchorU, data.anchorV)
//        }
//
//        override fun onClusterUpdated(cluster: Cluster<MapMarker>, marker: Marker) {
//            val data = getClusterIcon(cluster)
//            marker.setIcon(data.bitmapDescriptor)
//            marker.setAnchor(data.anchorU, data.anchorV)
//        }
//
//        override fun shouldRenderAsCluster(cluster: Cluster<MapMarker>): Boolean = cluster.size > 1
//
//        private fun getItemIcon(marker: MapMarker): IconData {
//            mapMarkerView.setContent(
//                circle = MapMarkerView.CircleContent.Marker,
//                title = marker.titleText
//            )
//            val icon: Bitmap = markerIconGenerator.makeIcon()
//            val middleBalloon = dpToPx(mapMarkerView.context, 24)
//            return IconData(
//                bitmapDescriptor = BitmapDescriptorFactory.fromBitmap(icon),
//                anchorU = middleBalloon / 2 / icon.width,
//                anchorV = 1f
//            )
//        }
//
//        private fun getClusterIcon(cluster: Cluster<MapMarker>): IconData {
//            mapMarkerView.setContent(
//                circle = MapMarkerView.CircleContent.Cluster(
//                    count = cluster.size
//                ),
//                title = null
//            )
//
//            val icon: Bitmap = markerIconGenerator.makeIcon()
//            val middleBalloon = dpToPx(context, 40)
//            return IconData(
//                bitmapDescriptor = BitmapDescriptorFactory.fromBitmap(icon),
//                anchorU = middleBalloon / 2 / icon.width,
//                anchorV = 1f
//            )
//        }
//    }

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}