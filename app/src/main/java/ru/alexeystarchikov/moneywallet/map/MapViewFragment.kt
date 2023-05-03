package ru.alexeystarchikov.moneywallet.map

import android.Manifest
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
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
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class MapViewFragment : FragmentBase(), OnMapReadyCallback, MenuProvider {
    private var gMap: GoogleMap? = null
    private val mViewModel: MapViewModel by activityViewModels()
    private var mMapItem: MenuItem? = null

    private var _binding: FragmentMapviewBinding? = null
    private val binding get() = _binding!!
    private val mLocationPermissionObserver =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions())
        { allow ->
            if (allow.values.all { it }) {
                lookupForLocation()
            }
        }

    private val mLocationObserverOwner: Observer<Location?> =
        Observer {
            if (it == null)
                return@Observer

            mCurrentLocation = it
            if (mNeedMoveCamera) {
                mLatitude = it.latitude
                mLongitude = it.longitude
                moveCameraTo(it.latitude, it.longitude)
            }

            mLocationObserver.removeObservers(requireActivity())
            lifecycle.removeObserver(mLocationObserver)
        }

    protected var mNeedMoveCamera = true
    protected var mCurrentLocation: Location? = null
    protected var mLatitude: Double? = null
    protected var mLongitude: Double? = null

    @Inject
    lateinit var mLocationObserver: LocationObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(mLocationObserver)
        mLocationObserver.observe(requireActivity(), mLocationObserverOwner)
        lookupForLocation()
    }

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
        ) {
            map.isMyLocationEnabled = true
            map.setOnMyLocationButtonClickListener {
                if (mLatitude != null && mLongitude != null) {
                    mNeedMoveCamera = true
                    moveCameraTo(mLatitude!!, mLongitude!!)
                    return@setOnMyLocationButtonClickListener true
                }
                return@setOnMyLocationButtonClickListener false
            }
        }

        if (mLatitude != null && mLongitude != null)
            moveCameraTo(mLatitude!!, mLongitude!!)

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
                .flatMapLatest { (mode, bounds) ->
                    mViewModel.get(
                        bounds.northeast.latitude,
                        bounds.northeast.longitude,
                        bounds.southwest.latitude,
                        bounds.southwest.longitude
                    )
                        .map { mode to it }
                }
                .collect { (mode, transactions) ->
                    val points = transactions
                        .map { LatLng(it.location.latitude, it.location.longitude) to it }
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
                mMapItem?.setIcon(R.drawable.ic_map_heatmap_24)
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

    override fun onDestroyView() {
        lifecycle.removeObserver(mLocationObserver)
        mLocationObserver.removeObservers(requireActivity())

        super.onDestroyView()

        _binding = null
    }

    protected fun moveCameraTo(lat: Double, lon: Double) {
        if (gMap != null && mNeedMoveCamera) {
            gMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 17f))
            mNeedMoveCamera = false
        }
    }

    private fun lookupForLocation() {
        if (ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
            && ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
        ) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                || ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            ) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.dialog_permissions_location_request_title)
                    .setMessage(R.string.dialog_permissions_location_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int ->
                        mLocationPermissionObserver.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show()
            } else {
                mLocationPermissionObserver.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            return
        }

        mLocationObserver.enable()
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
