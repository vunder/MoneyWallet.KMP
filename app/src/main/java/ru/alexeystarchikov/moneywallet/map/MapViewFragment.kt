package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.TileOverlay
import com.google.android.gms.maps.model.TileOverlayOptions
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.heatmaps.HeatmapTileProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

@AndroidEntryPoint
class MapViewFragment : FragmentBase(), OnMapReadyCallback, MenuProvider {
    private var gMap: GoogleMap? = null
    private val mViewModel: MapViewModel by activityViewModels()
    private var mMapItem: MenuItem? = null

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

    private var provider: HeatmapTileProvider? = null
    private var overlay: TileOverlay? = null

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

        lifecycleScope.launch {
            val dateFormat = PreferencesHelper.getTransactionDateFormat(requireContext())
            val formatter = SimpleDateFormat(dateFormat, Locale.getDefault())
            boundariesListener.boundariesFlow
                .flatMapLatest {
                    mViewModel.mode().map { mode ->
                        if (mode == 0) {
                            overlay?.remove()
                            provider = null
                        } else {
                            clusterManager.clearItems()
                            clusterManager.cluster()
                        }
                        mode to it
                    }
                }
                .flatMapLatest { data ->
                    val mode = data.first
                    val bounds = data.second
                    mViewModel.get(
                        bounds.northeast.latitude,
                        bounds.northeast.longitude,
                        bounds.southwest.latitude,
                        bounds.southwest.longitude
                    )
                        .map { bounds to it }
                        .map { mode to it }
                }
                .collect { (mode, data) ->
                    val bounds = data.first
                    val transactions = data.second
                    val points = transactions
                        .map { LatLng(it.location.latitude, it.location.longitude) to it }
//                        .filter { bounds.contains(it.first) }
                    if (mode == 0) {
                        val markers = points.map {
                            MapMarker(
                                it.second.transaction.id,
                                "${formatter.format(it.second.transaction.date)}: ${
                                    it.second.currency.amountToText(
                                        it.second.transaction.amount
                                    )
                                }",
                                it.first
                            )
                        }
                        clusterManager.clearItems()
                        clusterManager.addItems(markers)
                        clusterManager.cluster()
                    } else if (mode == 1) {
                        val heatPoints = points.map { it.first }
                        if (provider == null && points.isNotEmpty()) {
                            provider = HeatmapTileProvider.Builder()
                                .radius(30)
                                .data(heatPoints)
                                .build()
                            overlay =
                                map.addTileOverlay(TileOverlayOptions().tileProvider(provider!!))
                        } else {
                            overlay?.clearTileCache()
                            if (heatPoints.isNotEmpty())
                                provider?.setData(heatPoints)
                        }
                    }
                }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_mapview, menu)
        mMapItem = menu.findItem(R.id.map)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        menuItem.isChecked = true
        when (menuItem.itemId) {
            R.id.map_view_markers -> {
                mMapItem?.setTitle(R.string.transactions_on_map_heatmap)
                mMapItem?.setIcon(R.drawable.baseline_map_24)
                mViewModel.viewMarkers()
            }

            R.id.map_view_heat -> {
                mMapItem?.setTitle(R.string.transactions_on_map_markers)
                mMapItem?.setIcon(R.drawable.ic_map_markers_black_24dp)
                mViewModel.viewHeatmap()
            }
        }
        return true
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

    companion object {
        fun newInstance(): MapViewFragment =
            MapViewFragment().apply {
                arguments = Bundle()
            }
    }
}
